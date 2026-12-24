---
name: spring-petclinic-mcp
description: Playbook for Spring AI 2.1 Modern MCP (2026-07-28) WebFlux server on Spring PetClinic Microservices. Load only for MCP tools/resources/prompts, OpenApiToolParser, /mcp debugging, or MCP tests.
---

# Spring PetClinic MCP Playbook

## 1. Workflow
- Use `AGENTS.md` map; ignore `target/`, `.git/`, `.DS_Store`.
- Iterate with `mvn test -Dtest=ClassName`.
- Inspect APIs with `javap` instead of guessing from `~/.m2/repository/`:
  - `org/springframework/ai/spring-ai-autoconfigure-mcp-server-common/2.1.1/`
  - `org/springframework/ai/mcp-spring-webflux/2.1.1/`
  - `io/modelcontextprotocol/sdk/mcp-core/2.2.1/`

## 2. MCP Primitives (Spring AI `2.1.1`)
- Reactive `@McpTool`: return `Mono<T>`/`Flux<T>`, optional `McpAsyncNotifier`; requires `spring.ai.mcp.server.type: ASYNC`.
- Dynamic tools: `ToolCallbackProvider` (static startup) or `InMemoryAsyncToolRepository` + `McpChangeFeed` (`notifications/tools/list_changed`).
- Resources/prompts: `@McpResource` / `@McpPrompt` (auto-registered by `ModernServerSpecificationFactoryAutoConfiguration`).
- Avoid blocking I/O on WebFlux: inject `WebClient.Builder` (with timeouts) over `RestClient.create()`.
- Inject Jackson 3 `tools.jackson.databind.json.JsonMapper` (not Jackson 2 `ObjectMapper`).

## 3. OpenApiToolParser & Security Rules
- Parse with `ParseOptions` (`setResolve(true)`, `setResolveFully(true)`) so `$ref` resolves.
- Recursively convert `Schema<?>` for params & `requestBody` (`object` properties/required, `array` `items`, plain-text bodies like `genai` `POST /chatclient`).
- Handle Ant wildcards (`owners/*/pets/{petId}`), deduplicate overloaded `operationId`s (e.g., `VisitResource.read`), cap tool names ≤64 chars, skip `/error`.
- Build URLs via `UriComponentsBuilder.fromUriString(base).path(tpl).buildAndExpand(pathVars)`; expand `Collection<?>` query params (`petId=1&petId=2`).
- Return MCP `CallToolResult` with `isError(true)` (never raw `String.replace` on nullable `e.getMessage()`).
- Restrict `check_endpoint_health` to configured hosts (SSRF); use `.exchangeToMono(...)` to distinguish `2xx` / `4xx-5xx` / network error.

## 4. Testing
- Reuse `support/MockPetclinicServer` (JDK `HttpServer`, zero external deps); one static instance per test class.
- `@DynamicPropertySource` runs **before** `@BeforeAll` — lazily start mock server inside `@DynamicPropertySource`, stop in `@AfterAll`.
- No `reactor-test`: use `.block(Duration.ofSeconds(5))`. With `WebTestClient`, read `.expectBody(String.class)` to handle both JSON and SSE `data:` payloads.

## 5. Curl Templates (`http://localhost:8070/mcp`)
- `server/discover` (replace method for `tools/list`):
  `curl -sS -X POST http://localhost:8070/mcp -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" -H "Mcp-Method: server/discover" -H "MCP-Protocol-Version: 2026-07-28" -d '{"jsonrpc":"2.0","id":1,"method":"server/discover","params":{"_meta":{"io.modelcontextprotocol/protocolVersion":"2026-07-28","io.modelcontextprotocol/clientCapabilities":{}}}}'`
- `tools/call` (with SSE progress):
  `curl -sS -X POST http://localhost:8070/mcp -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" -H "Mcp-Method: tools/call" -H "Mcp-Name: check_endpoint_health" -H "MCP-Protocol-Version: 2026-07-28" -d '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"check_endpoint_health","arguments":{"url":"http://localhost:8081/actuator/health"},"_meta":{"io.modelcontextprotocol/protocolVersion":"2026-07-28","io.modelcontextprotocol/clientCapabilities":{},"progressToken":"hc-1"}}}'`
