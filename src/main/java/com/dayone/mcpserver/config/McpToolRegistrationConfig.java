package com.dayone.mcpserver.config;

import com.dayone.mcpserver.parser.OpenApiToolParser;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class McpToolRegistrationConfig {

	@Bean
	public ToolCallbackProvider petclinicApiTools(EndpointProperties properties, OpenApiToolParser parser) {
		List<ToolCallback> allTools = new ArrayList<>();

		properties.getServices().forEach((serviceName, apiDocsUrl) -> {
			allTools.addAll(parser.parseServiceToTools(serviceName, apiDocsUrl));
		});

		return ToolCallbackProvider.from(allTools);
	}
}
