package com.dayone.mcpserver.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OllamaHealthClient {

	private final RestClient ollamaRestClient;

	public OllamaHealthClient(RestClient.Builder restClientBuilder,
			@Value("${spring.ai.ollama.base-url}") String ollamaBaseUrl) {
		this.ollamaRestClient = restClientBuilder.baseUrl(ollamaBaseUrl).build();
	}

	public String listLocalModels() {
		return ollamaRestClient.get().uri("/api/tags").retrieve().body(String.class);
	}
}
