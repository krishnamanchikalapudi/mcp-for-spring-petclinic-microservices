package com.dayone.mcpserver;

import static org.assertj.core.api.Assertions.assertThat;

import com.dayone.mcpserver.support.AbstractMcpIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Integration tests running with the default {@code application.yml} settings
 * ({@code protocol=MODERN}, {@code type=SYNC}).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpServerIntegrationTest extends AbstractMcpIntegrationTest {

	@Test
	void actuatorHealth_returnsUp() {
		webTestClient.get().uri("/actuator/health").exchange().expectStatus().isOk().expectBody().jsonPath("$.status")
				.isEqualTo("UP");
	}

	@Test
	void serverDiscover_returnsModernCapabilitiesAndProtocolVersion() {
		String response = postWithMeta(1, "server/discover", null, "");

		List<String> versions = JsonPath.read(response, "$.result.supportedVersions");
		assertThat(versions).contains(PROTOCOL_VERSION);
		assertThat((Object) JsonPath.read(response, "$.result.capabilities.tools")).isNotNull();
	}

	@Test
	void toolsList_exposesDiscoveredPetclinicTools() {
		List<String> toolNames = listToolNames(2);
		assertThat(toolNames).contains("customers_findAll", "customers_findOwner", "customers_createOwner",
				"visits_read", "vets_showResourcesVetList", "genai_exchange");
		// Under current type=SYNC configuration, reactive Mono<String> @McpTool methods
		// are filtered out
		assertThat(toolNames).doesNotContain("get_current_time", "check_endpoint_health");
	}

	@Test
	void toolsCall_executesCustomersFindAll() {
		String response = callToolRaw(3, "customers_findAll", "{}");
		String text = JsonPath.read(extractFinalJson(response), "$.result.content[0].text");
		assertThat(text).contains("George", "Franklin");
		assertThat(response).doesNotContain("\"isError\":true");
	}

	@Test
	void toolsCall_executesCustomersFindOwnerWithPathArg() {
		String text = callToolText(4, "customers_findOwner", "{\"ownerId\": 7}");
		assertThat(text).contains("7", "George");
	}

	@Test
	void modernProtocol_rejectsMissingMcpMethodHeader() {
		String body = """
				{
				  "jsonrpc": "2.0",
				  "id": 5,
				  "method": "tools/list",
				  "params": {
				    "_meta": {
				      "io.modelcontextprotocol/protocolVersion": "%s",
				      "io.modelcontextprotocol/clientCapabilities": {}
				    }
				  }
				}
				""".formatted(PROTOCOL_VERSION);

		String response = mcpPost(null, null, body).expectBody(String.class).returnResult().getResponseBody();

		assertThat(response).contains("Mcp-Method");
	}

	@Test
	void modernProtocol_rejectsMissingMcpNameHeaderOnToolsCall() {
		String body = """
				{
				  "jsonrpc": "2.0",
				  "id": 6,
				  "method": "tools/call",
				  "params": {
				    "name": "customers_findAll",
				    "arguments": {},
				    "_meta": {
				      "io.modelcontextprotocol/protocolVersion": "%s",
				      "io.modelcontextprotocol/clientCapabilities": {}
				    }
				  }
				}
				""".formatted(PROTOCOL_VERSION);

		String response = mcpPost("tools/call", null, body).expectBody(String.class).returnResult().getResponseBody();

		assertThat(response).contains("Mcp-Name");
	}

	@Test
	void modernProtocol_rejectsMissingParamsMeta() {
		String body = """
				{
				  "jsonrpc": "2.0",
				  "id": 7,
				  "method": "tools/list",
				  "params": {}
				}
				""";

		String response = mcpPost("tools/list", null, body).expectBody(String.class).returnResult().getResponseBody();

		assertThat(response).contains("params._meta is required");
	}
}
