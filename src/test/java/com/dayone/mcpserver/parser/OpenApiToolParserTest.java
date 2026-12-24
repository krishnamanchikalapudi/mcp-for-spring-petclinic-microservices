package com.dayone.mcpserver.parser;

import static org.assertj.core.api.Assertions.assertThat;

import com.dayone.mcpserver.support.AbstractMockServerTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;

class OpenApiToolParserTest extends AbstractMockServerTest {

	private final OpenApiToolParser parser = new OpenApiToolParser();
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void parseServiceToTools_discoversPetclinicOperationsAndSchemas() throws Exception {
		List<ToolCallback> tools = parser.parseServiceToTools("customers", server.apiDocsUrl("customers"));
		Map<String, ToolCallback> byName = indexByName(tools);

		assertThat(byName).containsOnlyKeys("customers_findAll", "customers_findOwner", "customers_createOwner");

		ToolCallback findAll = byName.get("customers_findAll");
		assertThat(findAll.getToolDefinition().description()).startsWith("[customers]");

		JsonNode findOwnerSchema = objectMapper
				.readTree(byName.get("customers_findOwner").getToolDefinition().inputSchema());
		assertThat(findOwnerSchema.path("properties").path("ownerId").path("type").asText()).isEqualTo("integer");
		assertThat(findOwnerSchema.path("required")).extracting(JsonNode::asText).containsExactly("ownerId");

		JsonNode createOwnerSchema = objectMapper
				.readTree(byName.get("customers_createOwner").getToolDefinition().inputSchema());
		assertThat(createOwnerSchema.path("properties").has("body")).isTrue();
		assertThat(createOwnerSchema.path("required")).extracting(JsonNode::asText).containsExactly("body");
	}

	@Test
	void dynamicRestTool_executesGetRequest() {
		Map<String, ToolCallback> tools = indexByName(
				parser.parseServiceToTools("customers", server.apiDocsUrl("customers")));
		ToolCallback findAll = tools.get("customers_findAll");

		assertThat(findAll.call("{}")).contains("George", "Franklin");
		assertThat(findAll.call(null)).contains("George", "Franklin");
		assertThat(findAll.call("   ")).contains("George", "Franklin");
	}

	@Test
	void dynamicRestTool_substitutesPathParameters() {
		Map<String, ToolCallback> tools = indexByName(
				parser.parseServiceToTools("customers", server.apiDocsUrl("customers")));
		String response = tools.get("customers_findOwner").call("{\"ownerId\":42}");

		assertThat(response).contains("\"id\":42", "George", "Franklin");
	}

	@Test
	void dynamicRestTool_sendsJsonRequestBodyOnPost() {
		Map<String, ToolCallback> tools = indexByName(
				parser.parseServiceToTools("customers", server.apiDocsUrl("customers")));
		String response = tools.get("customers_createOwner")
				.call("{\"body\":{\"firstName\":\"Betty\",\"lastName\":\"Davis\"}}");

		assertThat(response).contains("\"created\":true", "Betty", "Davis");
	}

	@Test
	void dynamicRestTool_forwardsQueryParameters() {
		Map<String, ToolCallback> tools = indexByName(
				parser.parseServiceToTools("visits", server.apiDocsUrl("visits")));
		String response = tools.get("visits_read").call("{\"petId\":7}");

		assertThat(response).contains("\"query\":\"petId=7\"", "\"petId\":7");
	}

	@Test
	void parseServiceToTools_returnsEmptyListWhenSpecUnreachable() {
		List<ToolCallback> tools = parser.parseServiceToTools("missing", "http://127.0.0.1:1/api-docs");

		assertThat(tools).isEmpty();
	}

	@Test
	void dynamicRestTool_handlesDownstreamServerErrorGracefully() throws Exception {
		Map<String, ToolCallback> tools = indexByName(
				parser.parseServiceToTools("error-service", server.apiDocsUrl("error-service")));
		String response = tools.get("error-service_failCall").call("{}");

		JsonNode node = objectMapper.readTree(response);
		assertThat(node.has("error")).isTrue();
	}

	private static Map<String, ToolCallback> indexByName(List<ToolCallback> tools) {
		return tools.stream().collect(Collectors.toMap(t -> t.getToolDefinition().name(), Function.identity()));
	}
}
