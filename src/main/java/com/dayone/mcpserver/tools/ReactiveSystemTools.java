package com.dayone.mcpserver.tools;

import io.modelcontextprotocol.modern.server.McpAsyncNotifier;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class ReactiveSystemTools {

	private final WebClient webClient;

	public ReactiveSystemTools(WebClient.Builder webClientBuilder) {
		this.webClient = webClientBuilder.build();
	}

	@McpTool(name = "get_current_time", description = "Returns the current local date and time in ISO format")
	public Mono<String> getCurrentTime() {
		return Mono.fromSupplier(() -> LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
	}

	@McpTool(name = "check_endpoint_health", description = "Performs a non-blocking HTTP GET check on a given URL and reports its status")
	public Mono<String> checkEndpointHealth(McpAsyncNotifier notifier,
			@McpToolParam(description = "Full URL to check, e.g., http://localhost:11434/api/tags") String url) {

		return notifier.progress(0.2, 1.0, "Sending non-blocking request to " + url)
				.then(webClient.get().uri(url).retrieve().toBodilessEntity().timeout(Duration.ofSeconds(5))
						.flatMap(response -> notifier.progress(1.0, 1.0, "Health check complete")
								.thenReturn("Healthy: " + url + " returned HTTP " + response.getStatusCode().value()))
						.onErrorResume(err -> Mono.just("Unreachable: " + url + " (" + err.getMessage() + ")")));
	}
}
