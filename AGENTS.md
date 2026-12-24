# AGENTS.md — mcp-for-spring-petclinic-microservices

Providers: OpenAI Codex, Gemini/Antigravity, GitHub Copilot. Load `.agents/skills/spring-petclinic-mcp/SKILL.md` ONLY for MCP tools/resources/prompts, `OpenApiToolParser`, `/mcp` protocol, or tests.

## Stack
Java `25` | Spring Boot `4.2.1` (WebFlux, Actuator, Jackson 3 `tools.jackson.*`) | Spring AI `2.1.1` (`spring-ai-starter-mcp-server-webflux`, `ollama`) | MCP SDK `2.2.1` (`MODERN` `2026-07-28`, `POST /mcp`) | `swagger-parser:2.1.49` | JUnit `6.1.3`

## Map (skip directory scans)
- Main `src/main/java/com/dayone/mcpserver/`: `WebfluxMcpServerApplication`, `config/{EndpointProperties,McpToolRegistrationConfig}`, `parser/OpenApiToolParser`, `tools/ReactiveSystemTools` (`get_current_time`, `check_endpoint_health`), `service/{AiAssistantService,OllamaHealthClient}` (unused)
- Config/script: `src/main/resources/application.yml`, `config/pmd-ruleset.xml`, `run.sh` (`BUILD`/`CHECK`; `START`/`STOP` unwired)
- Test `src/test/java/com/dayone/mcpserver/`: `support/{MockPetclinicServer,AbstractMockServerTest,AbstractMcpIntegrationTest,TestSummaryListener}`, `parser/OpenApiToolParserTest`, `tools/ReactiveSystemToolsTest`, `McpServerIntegrationTest` (`SYNC`), `ReactiveMcpServerAsyncIntegrationTest` (`ASYNC`)

## Ports
`8070` MCP (`/mcp`,`/actuator/health`) | `11434` Ollama (`qwen3.5:2b`) | `8081` customers, `8082` visits, `8083` vets, `8084` genai (`/api-docs`) | `8080` api-gateway (never bind MCP here) | `8888`/`8761`/`9090` config/eureka/admin

## Commands
Build: `mvn clean install` (`process-sources` runs Spotless `apply` → PMD `check` → CPD `cpd-check` before `compile`; fails on unused vars/members or duplicate methods) | Test: `mvn test` (self-contained) | One: `mvn test -Dtest=ClassName` | Run: `java -jar target/spring-petclinic-mcp-server-0.0.1-SNAPSHOT.jar --server.port=8070`

## Invariants
- `spring.ai.mcp.server.type: ASYNC` required for `Mono<T>` `@McpTool` + `McpAsyncNotifier` (`SYNC` silently drops via `ModernMethodSupport.filterAsyncReturnTypeMethods`).
- Modern MCP `2026-07-28`: `POST /mcp`; headers `Content-Type: application/json`, `Accept: application/json, text/event-stream`, `Mcp-Method`, `MCP-Protocol-Version: 2026-07-28` (+ `Mcp-Name` for `tools/call`,`prompts/get`,`resources/read`); `params._meta` needs `io.modelcontextprotocol/protocolVersion` & `io.modelcontextprotocol/clientCapabilities`.
- `server/discover` returns `result.supportedVersions`; SSE progress needs `params._meta.progressToken`.
- Boot 4: Jackson 3 (`JsonMapper`), `WebTestClient` in `spring-test`, no `reactor-test` (use `.block(Duration.ofSeconds(5))`).

## Low-Token Policy (Mandatory)
- Use map above; never scan/grep `target/`, `.git/`, `.DS_Store`.
- Batch independent reads/edits in parallel; read targeted line ranges only.
- Chain shell cmds (`&&`/`;`), filter Maven output (`-q` or summary grep), run single tests while iterating.
- Keep replies concise; don't echo unchanged files or repeat tool output. Skip `SKILL.md` for non-MCP tasks.

## End-of-Response Footer (Mandatory, 1 line)
Use exact host metrics if exposed; otherwise label `est.` (never fabricate billing counts):
`Usage: ~<used> tokens (est.) | Reduced: ~<saved> tokens vs. unguided scan (est.) | Compute saved: <avoided turns/reads/runs>`
