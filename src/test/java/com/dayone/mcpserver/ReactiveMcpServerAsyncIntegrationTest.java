package com.dayone.mcpserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.dayone.mcpserver.support.AbstractMcpIntegrationTest;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Integration tests verifying Modern MCP behavior when
 * {@code spring.ai.mcp.server.type=ASYNC} is enabled, ensuring both reactive
 * {@code @McpTool} methods and OpenAPI-discovered tools work together.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.ai.mcp.server.type=ASYNC")
class ReactiveMcpServerAsyncIntegrationTest extends AbstractMcpIntegrationTest {

	@Test
	void asyncMode_toolsListIncludesBothReactiveAndOpenApiTools() {
		List<String> toolNames = listToolNames(1);
		assertThat(toolNames).contains("get_current_time", "check_endpoint_health", "customers_findAll", "visits_read",
				"vets_showResourcesVetList", "genai_exchange");
	}

	@Test
	void asyncMode_toolsCallExecutesGetCurrentTime() {
		String text = callToolText(2, "get_current_time", "{}");
		assertThat(text).isNotBlank();
		String normalized = text.replaceAll("^\"|\"$", "");
		assertThatCode(() -> LocalDateTime.parse(normalized)).doesNotThrowAnyException();
	}

	@Test
	void asyncMode_toolsCallExecutesCheckEndpointHealthWithProgress() {
		String healthUrl = ensureMockServer().healthUrl();
		String body = """
				{
				  "jsonrpc": "2.0",
				  "id": 3,
				  "method": "tools/call",
				  "params": {
				    "name": "check_endpoint_health",
				    "arguments": { "url": "%s" },
				    "_meta": {
				      "io.modelcontextprotocol/protocolVersion": "%s",
				      "io.modelcontextprotocol/clientCapabilities": {},
				      "progressToken": "hc-1"
				    }
				  }
				}
				""".formatted(healthUrl, PROTOCOL_VERSION);

		String response = mcpPost("tools/call", "check_endpoint_health", body).expectStatus().isOk()
				.expectBody(String.class).returnResult().getResponseBody();

		assertThat(response).contains("notifications/progress", "Health check complete", "Healthy:", "HTTP 200");
	}

	@Test
	void asyncMode_toolsCallExecutesOpenApiTool() {
		String text = callToolText(4, "vets_showResourcesVetList", "{}");
		assertThat(text).contains("James", "Carter");
	}
}
