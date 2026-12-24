package com.dayone.mcpserver.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Lightweight embedded HTTP server simulating Spring PetClinic microservice
 * OpenAPI specs and REST endpoints for isolated unit and integration tests.
 */
public final class MockPetclinicServer implements AutoCloseable {

	private final HttpServer server;
	private final int port;

	public MockPetclinicServer() {
		try {
			this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to start MockPetclinicServer", e);
		}
		this.port = server.getAddress().getPort();
		registerRoutes();
		this.server.start();
	}

	public int getPort() {
		return port;
	}

	public String baseUrl() {
		return "http://127.0.0.1:" + port;
	}

	public String apiDocsUrl(String service) {
		return baseUrl() + "/" + service + "/api-docs";
	}

	public String healthUrl() {
		return baseUrl() + "/actuator/health";
	}

	public String unhealthyUrl() {
		return baseUrl() + "/actuator/down";
	}

	public String serverErrorUrl() {
		return baseUrl() + "/error-500";
	}

	private void registerRoutes() {
		server.createContext("/customers/api-docs", exchange -> sendJson(exchange, 200, customersOpenApi()));
		server.createContext("/visits/api-docs", exchange -> sendJson(exchange, 200, visitsOpenApi()));
		server.createContext("/vets/api-docs", exchange -> sendJson(exchange, 200, vetsOpenApi()));
		server.createContext("/genai/api-docs", exchange -> sendJson(exchange, 200, genaiOpenApi()));
		server.createContext("/error-service/api-docs", exchange -> sendJson(exchange, 200, errorServiceOpenApi()));

		server.createContext("/owners", this::handleOwners);
		server.createContext("/pets/visits", this::handleVisits);
		server.createContext("/vets",
				exchange -> sendJson(exchange, 200, "[{\"id\":1,\"firstName\":\"James\",\"lastName\":\"Carter\"}]"));
		server.createContext("/chatclient", exchange -> {
			if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
				exchange.getRequestBody().readAllBytes();
				sendText(exchange, 200, "PetClinic assistant response");
			} else {
				sendJson(exchange, 405, "{\"error\":\"method not allowed\"}");
			}
		});
		server.createContext("/actuator/health", exchange -> sendJson(exchange, 200, "{\"status\":\"UP\"}"));
		server.createContext("/actuator/down", exchange -> sendJson(exchange, 503, "{\"status\":\"DOWN\"}"));
		server.createContext("/error-500", exchange -> sendJson(exchange, 500, "{\"error\":\"internal failure\"}"));
	}

	private void handleOwners(HttpExchange exchange) throws IOException {
		String method = exchange.getRequestMethod();
		String path = exchange.getRequestURI().getPath();

		if ("GET".equalsIgnoreCase(method) && "/owners".equals(path)) {
			sendJson(exchange, 200, "[{\"id\":1,\"firstName\":\"George\",\"lastName\":\"Franklin\"}]");
			return;
		}
		if ("POST".equalsIgnoreCase(method) && "/owners".equals(path)) {
			String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
			if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
				sendJson(exchange, 415, "{\"error\":\"Expected application/json\"}");
				return;
			}
			String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			String payload = requestBody.isBlank() ? "{}" : requestBody;
			sendJson(exchange, 201, "{\"id\":11,\"created\":true,\"received\":" + payload + "}");
			return;
		}
		if ("GET".equalsIgnoreCase(method) && path.startsWith("/owners/")) {
			String ownerId = path.substring("/owners/".length());
			sendJson(exchange, 200, "{\"id\":" + ownerId + ",\"firstName\":\"George\",\"lastName\":\"Franklin\"}");
			return;
		}
		sendJson(exchange, 404, "{\"error\":\"not found\"}");
	}

	private void handleVisits(HttpExchange exchange) throws IOException {
		String rawQuery = exchange.getRequestURI().getRawQuery();
		String queryValue = rawQuery != null ? rawQuery : "";
		String petId = "0";
		for (String pair : queryValue.split("&")) {
			if (pair.startsWith("petId=")) {
				petId = pair.substring("petId=".length());
				break;
			}
		}
		String response = "{\"items\":[{\"id\":1,\"petId\":" + petId + ",\"description\":\"rabies shot\"}],\"query\":\""
				+ escapeJson(queryValue) + "\"}";
		sendJson(exchange, 200, response);
	}

	private String customersOpenApi() {
		return """
				{
				  "openapi": "3.0.1",
				  "info": { "title": "Customers Service API", "version": "1.0" },
				  "servers": [ { "url": "%s" } ],
				  "paths": {
				    "/owners": {
				      "get": {
				        "operationId": "findAll",
				        "summary": "List all owners",
				        "responses": { "200": { "description": "OK" } }
				      },
				      "post": {
				        "operationId": "createOwner",
				        "summary": "Create a new owner",
				        "requestBody": {
				          "required": true,
				          "content": {
				            "application/json": {
				              "schema": { "type": "object" }
				            }
				          }
				        },
				        "responses": { "201": { "description": "Created" } }
				      }
				    },
				    "/owners/{ownerId}": {
				      "get": {
				        "operationId": "findOwner",
				        "summary": "Find an owner by ID",
				        "parameters": [
				          {
				            "name": "ownerId",
				            "in": "path",
				            "required": true,
				            "description": "ID of the owner",
				            "schema": { "type": "integer" }
				          }
				        ],
				        "responses": { "200": { "description": "OK" } }
				      }
				    }
				  }
				}
				""".formatted(baseUrl());
	}

	private String visitsOpenApi() {
		return """
				{
				  "openapi": "3.0.1",
				  "info": { "title": "Visits Service API", "version": "1.0" },
				  "servers": [ { "url": "%s" } ],
				  "paths": {
				    "/pets/visits": {
				      "get": {
				        "operationId": "read",
				        "summary": "List visits for a pet",
				        "parameters": [
				          {
				            "name": "petId",
				            "in": "query",
				            "required": true,
				            "description": "Pet ID",
				            "schema": { "type": "integer" }
				          }
				        ],
				        "responses": { "200": { "description": "OK" } }
				      }
				    }
				  }
				}
				""".formatted(baseUrl());
	}

	private String vetsOpenApi() {
		return """
				{
				  "openapi": "3.0.1",
				  "info": { "title": "Vets Service API", "version": "1.0" },
				  "servers": [ { "url": "%s" } ],
				  "paths": {
				    "/vets": {
				      "get": {
				        "operationId": "showResourcesVetList",
				        "summary": "List all veterinarians",
				        "responses": { "200": { "description": "OK" } }
				      }
				    }
				  }
				}
				""".formatted(baseUrl());
	}

	private String genaiOpenApi() {
		return """
				{
				  "openapi": "3.0.1",
				  "info": { "title": "GenAI Service API", "version": "1.0" },
				  "servers": [ { "url": "%s" } ],
				  "paths": {
				    "/chatclient": {
				      "post": {
				        "operationId": "exchange",
				        "summary": "Send a chat message to PetClinic AI",
				        "requestBody": {
				          "required": true,
				          "content": {
				            "text/plain": {
				              "schema": { "type": "string" }
				            }
				          }
				        },
				        "responses": { "200": { "description": "OK" } }
				      }
				    }
				  }
				}
				""".formatted(baseUrl());
	}

	private String errorServiceOpenApi() {
		return """
				{
				  "openapi": "3.0.1",
				  "info": { "title": "Error Service API", "version": "1.0" },
				  "servers": [ { "url": "%s" } ],
				  "paths": {
				    "/error-500": {
				      "get": {
				        "operationId": "failCall",
				        "summary": "Always returns HTTP 500",
				        "responses": { "500": { "description": "Internal Server Error" } }
				      }
				    }
				  }
				}
				""".formatted(baseUrl());
	}

	private static void sendJson(HttpExchange exchange, int status, String body) throws IOException {
		send(exchange, status, "application/json", body);
	}

	private static void sendText(HttpExchange exchange, int status, String body) throws IOException {
		send(exchange, status, "text/plain; charset=utf-8", body);
	}

	private static void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().set("Content-Type", contentType);
		exchange.sendResponseHeaders(status, bytes.length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(bytes);
		}
	}

	private static String escapeJson(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	@Override
	public void close() {
		server.stop(0);
	}
}
