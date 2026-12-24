package com.dayone.mcpserver.support;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Shared setup and Modern MCP ({@code 2026-07-28}) HTTP helpers for WebFlux
 * integration tests.
 */
public abstract class AbstractMcpIntegrationTest {

	protected static final String PROTOCOL_VERSION = "2026-07-28";
	private static MockPetclinicServer mockServer;

	@LocalServerPort
	protected int port;

	protected WebTestClient webTestClient;

	protected static synchronized MockPetclinicServer ensureMockServer() {
		if (mockServer == null) {
			mockServer = new MockPetclinicServer();
		}
		return mockServer;
	}

	@DynamicPropertySource
	static void registerPetclinicProperties(DynamicPropertyRegistry registry) {
		MockPetclinicServer server = ensureMockServer();
		registry.add("app.endpoints.services.customers", () -> server.apiDocsUrl("customers"));
		registry.add("app.endpoints.services.visits", () -> server.apiDocsUrl("visits"));
		registry.add("app.endpoints.services.vets", () -> server.apiDocsUrl("vets"));
		registry.add("app.endpoints.services.genai", () -> server.apiDocsUrl("genai"));
	}

	@AfterAll
	static void stopMockServer() {
		if (mockServer != null) {
			mockServer.close();
			mockServer = null;
		}
	}

	@BeforeEach
	void setUpClient() {
		this.webTestClient = WebTestClient.bindToServer().baseUrl("http://localhost:" + port)
				.responseTimeout(Duration.ofSeconds(10)).build();
	}

	protected WebTestClient.ResponseSpec mcpPost(String mcpMethod, String mcpName, String jsonBody) {
		WebTestClient.RequestBodySpec request = webTestClient.post().uri("/mcp").contentType(MediaType.APPLICATION_JSON)
				.accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
				.header("MCP-Protocol-Version", PROTOCOL_VERSION);

		if (mcpMethod != null) {
			request.header("Mcp-Method", mcpMethod);
		}
		if (mcpName != null) {
			request.header("Mcp-Name", mcpName);
		}

		return request.bodyValue(jsonBody).exchange();
	}

	protected String postWithMeta(int id, String method, String mcpName, String extraParamsJson) {
		String body = """
				{
				  "jsonrpc": "2.0",
				  "id": %d,
				  "method": "%s",
				  "params": {
				    %s"_meta": {
				      "io.modelcontextprotocol/protocolVersion": "%s",
				      "io.modelcontextprotocol/clientCapabilities": {}
				    }
				  }
				}
				""".formatted(id, method, extraParamsJson, PROTOCOL_VERSION);

		return mcpPost(method, mcpName, body).expectStatus().isOk().expectBody(String.class).returnResult()
				.getResponseBody();
	}

	protected List<String> listToolNames(int id) {
		String response = postWithMeta(id, "tools/list", null, "");
		return JsonPath.read(extractFinalJson(response), "$.result.tools[*].name");
	}

	protected String callToolRaw(int id, String toolName, String argumentsJson) {
		String paramsPrefix = "\"name\": \"%s\", \"arguments\": %s, ".formatted(toolName, argumentsJson);
		return postWithMeta(id, "tools/call", toolName, paramsPrefix);
	}

	protected String callToolText(int id, String toolName, String argumentsJson) {
		String response = callToolRaw(id, toolName, argumentsJson);
		return JsonPath.read(extractFinalJson(response), "$.result.content[0].text");
	}

	protected static String extractFinalJson(String rawResponse) {
		if (rawResponse == null) {
			return "";
		}
		String trimmed = rawResponse.trim();
		if (trimmed.startsWith("{")) {
			return trimmed;
		}
		String lastData = "";
		for (String line : trimmed.split("\\R")) {
			if (line.startsWith("data:")) {
				lastData = line.substring("data:".length()).trim();
			}
		}
		return lastData.isEmpty() ? trimmed : lastData;
	}
}
