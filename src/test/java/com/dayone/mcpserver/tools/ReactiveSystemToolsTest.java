package com.dayone.mcpserver.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dayone.mcpserver.support.AbstractMockServerTest;
import io.modelcontextprotocol.modern.server.McpAsyncNotifier;
import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

class ReactiveSystemToolsTest extends AbstractMockServerTest {

	private final ReactiveSystemTools tools = new ReactiveSystemTools(WebClient.builder());

	@Test
	void getCurrentTime_returnsValidIsoLocalDateTime() {
		String result = tools.getCurrentTime().block(Duration.ofSeconds(5));

		assertThat(result).isNotBlank();
		assertThatCode(() -> LocalDateTime.parse(result)).doesNotThrowAnyException();
	}

	@Test
	void checkEndpointHealth_reportsHealthyAndEmitsProgressFor200() {
		McpAsyncNotifier notifier = mockNotifier();

		String result = tools.checkEndpointHealth(notifier, server.healthUrl()).block(Duration.ofSeconds(5));

		assertThat(result).startsWith("Healthy:").contains(server.healthUrl(), "HTTP 200");
		verify(notifier).progress(eq(0.2), eq(1.0), anyString());
		verify(notifier).progress(eq(1.0), eq(1.0), eq("Health check complete"));
	}

	@Test
	void checkEndpointHealth_reportsUnreachableFor503() {
		McpAsyncNotifier notifier = mockNotifier();

		String result = tools.checkEndpointHealth(notifier, server.unhealthyUrl()).block(Duration.ofSeconds(5));

		assertThat(result).startsWith("Unreachable:").contains("503");
	}

	@Test
	void checkEndpointHealth_reportsUnreachableForClosedPort() {
		McpAsyncNotifier notifier = mockNotifier();

		String result = tools.checkEndpointHealth(notifier, "http://127.0.0.1:1/actuator/health")
				.block(Duration.ofSeconds(5));

		assertThat(result).startsWith("Unreachable:");
	}

	private static McpAsyncNotifier mockNotifier() {
		McpAsyncNotifier notifier = mock(McpAsyncNotifier.class);
		when(notifier.progress(anyDouble(), any(), anyString())).thenReturn(Mono.empty());
		return notifier;
	}
}
