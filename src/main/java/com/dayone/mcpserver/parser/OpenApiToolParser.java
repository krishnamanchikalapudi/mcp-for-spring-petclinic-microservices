package com.dayone.mcpserver.parser;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.parser.OpenAPIV3Parser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenApiToolParser {

	private static final Logger log = LoggerFactory.getLogger(OpenApiToolParser.class);
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final RestClient restClient = RestClient.create();

	public List<ToolCallback> parseServiceToTools(String serviceName, String apiDocsUrl) {
		List<ToolCallback> tools = new ArrayList<>();
		OpenAPI openAPI = new OpenAPIV3Parser().read(apiDocsUrl);

		if (openAPI == null || openAPI.getPaths() == null) {
			log.warn("Could not parse OpenAPI spec for service '{}' at {}", serviceName, apiDocsUrl);
			return tools;
		}

		String baseUrl = resolveBaseUrl(openAPI, apiDocsUrl);

		openAPI.getPaths().forEach((path, pathItem) -> {
			Map<PathItem.HttpMethod, Operation> operations = pathItem.readOperationsMap();
			operations.forEach((httpMethod, operation) -> {
				String toolName = buildToolName(serviceName, httpMethod.name(), path, operation);
				String description = buildDescription(serviceName, operation, httpMethod.name(), path);
				String inputSchema = buildJsonSchema(operation);

				ToolDefinition definition = DefaultToolDefinition.builder().name(toolName).description(description)
						.inputSchema(inputSchema).build();

				tools.add(new DynamicRestToolCallback(definition, baseUrl, path, httpMethod.name(), operation));
			});
		});

		log.info("Registered {} MCP tools from {} ({})", tools.size(), serviceName, apiDocsUrl);
		return tools;
	}

	private String resolveBaseUrl(OpenAPI openAPI, String apiDocsUrl) {
		if (openAPI.getServers() != null && !openAPI.getServers().isEmpty()) {
			String serverUrl = openAPI.getServers().get(0).getUrl();
			if (serverUrl != null && serverUrl.startsWith("http")) {
				return serverUrl;
			}
		}
		URI uri = URI.create(apiDocsUrl);
		return uri.getScheme() + "://" + uri.getAuthority();
	}

	private String buildToolName(String serviceName, String method, String path, Operation op) {
		if (op.getOperationId() != null && !op.getOperationId().isBlank()) {
			return serviceName + "_" + op.getOperationId().replaceAll("[^a-zA-Z0-9_-]", "_");
		}
		String sanitizedPath = path.replaceAll("[^a-zA-Z0-9]", "_").replaceAll("_+", "_");
		return serviceName + "_" + method.toLowerCase() + sanitizedPath;
	}

	private String buildDescription(String serviceName, Operation op, String method, String path) {
		String summary = op.getSummary() != null ? op.getSummary() : "";
		String desc = op.getDescription() != null ? op.getDescription() : "";
		String combined = (summary + " " + desc).trim();
		return combined.isEmpty()
				? String.format("[%s] %s %s", serviceName, method, path)
				: String.format("[%s] %s", serviceName, combined);
	}

	private String buildJsonSchema(Operation operation) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "object");

		Map<String, Object> properties = new LinkedHashMap<>();
		List<String> required = new ArrayList<>();

		if (operation.getParameters() != null) {
			for (Parameter param : operation.getParameters()) {
				Map<String, Object> propDetails = new LinkedHashMap<>();
				String type = (param.getSchema() != null && param.getSchema().getType() != null)
						? param.getSchema().getType()
						: "string";
				propDetails.put("type", type);
				if (param.getDescription() != null) {
					propDetails.put("description", param.getDescription());
				}
				properties.put(param.getName(), propDetails);

				if (Boolean.TRUE.equals(param.getRequired())) {
					required.add(param.getName());
				}
			}
		}

		if (operation.getRequestBody() != null) {
			Map<String, Object> bodyDetails = new LinkedHashMap<>();
			bodyDetails.put("type", "object");
			bodyDetails.put("description", "JSON request payload");
			properties.put("body", bodyDetails);
			if (Boolean.TRUE.equals(operation.getRequestBody().getRequired())) {
				required.add("body");
			}
		}

		schema.put("properties", properties);
		if (!required.isEmpty()) {
			schema.put("required", required);
		}

		try {
			return objectMapper.writeValueAsString(schema);
		} catch (Exception e) {
			return "{\"type\":\"object\",\"properties\":{}}";
		}
	}

	private class DynamicRestToolCallback implements ToolCallback {

		private final ToolDefinition toolDefinition;
		private final String baseUrl;
		private final String pathTemplate;
		private final String httpMethod;
		private final Operation operation;

		DynamicRestToolCallback(ToolDefinition toolDefinition, String baseUrl, String pathTemplate, String httpMethod,
				Operation operation) {
			this.toolDefinition = toolDefinition;
			this.baseUrl = baseUrl;
			this.pathTemplate = pathTemplate;
			this.httpMethod = httpMethod;
			this.operation = operation;
		}

		@Override
		public ToolDefinition getToolDefinition() {
			return toolDefinition;
		}

		@Override
		public String call(String toolInput) {
			try {
				Map<String, Object> args = (toolInput == null || toolInput.isBlank())
						? Map.of()
						: objectMapper.readValue(toolInput, new TypeReference<>() {
						});

				String resolvedPath = pathTemplate;
				Map<String, Object> queryParams = new HashMap<>();

				if (operation.getParameters() != null) {
					for (Parameter param : operation.getParameters()) {
						Object val = args.get(param.getName());
						if (val != null) {
							if ("path".equalsIgnoreCase(param.getIn())) {
								resolvedPath = resolvedPath.replace("{" + param.getName() + "}", val.toString());
							} else if ("query".equalsIgnoreCase(param.getIn())) {
								queryParams.put(param.getName(), val);
							}
						}
					}
				}

				UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(baseUrl + resolvedPath);
				queryParams.forEach(uriBuilder::queryParam);

				RestClient.RequestBodySpec requestSpec = restClient.method(HttpMethod.valueOf(httpMethod))
						.uri(uriBuilder.build().toUri());

				if (args.containsKey("body") && args.get("body") != null) {
					requestSpec.contentType(MediaType.APPLICATION_JSON).body(args.get("body"));
				}

				String response = requestSpec.retrieve().body(String.class);
				return response != null ? response : "{\"status\":\"success\"}";

			} catch (Exception e) {
				log.error("Error executing tool {}: {}", toolDefinition.name(), e.getMessage());
				return "{\"error\": \"" + e.getMessage().replace("\"", "'") + "\"}";
			}
		}
	}
}
