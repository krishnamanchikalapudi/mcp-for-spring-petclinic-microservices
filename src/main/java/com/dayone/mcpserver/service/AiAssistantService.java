package com.dayone.mcpserver.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiAssistantService {

	private final ChatClient chatClient;

	// Spring Boot automatically injects the ChatClient configured with
	// spring.ai.ollama.base-url
	public AiAssistantService(ChatClient.Builder chatClientBuilder) {
		this.chatClient = chatClientBuilder.build();
	}

	public String ask(String prompt) {
		return chatClient.prompt(prompt).call().content();
	}
}
