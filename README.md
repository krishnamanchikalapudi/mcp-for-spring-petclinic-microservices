# mcp-for-spring-petclinic-microservices
Build, integrate, and test Model Context Protocol (MCP) servers and clients with Spring AI, Spring Boot, and Spring PetClinic Microservices. Includes tool discovery, resources, prompts, Ollama integration, and automated client test cases.

## Prerequisite: 
### OLLAMA
 - Install Ollama on local machine with model `qwen3.5:2b`
    ```bash
    curl -fsSL https://ollama.com/install.sh | sh && ollama run qwen3.5:2b
    ```
 - Validate Ollama service `qwen3.5:2b`
    ```bash
    curl http://localhost:11434/api/chat -d '{"model":"qwen3.5:2b","messages":[{"role":"user","content":"Hello, who are you?"}],"stream":false}'
    ```
### Spring PetClinic Microservices
 - Clone Spring PetClinic Microservices from https://github.com/krishnamanchikalapudi/spring-petclinic-microservices
    ```bash
    git clone -b develop git@github.com:krishnamanchikalapudi/spring-petclinic-microservices.git
    cd spring-petclinic-microservices
    ```
 - Update file `./spring-petclinic-genai-service/pom.xml`
    ```xml
    <dependency>
        <groupId>org.springframework.ai</groupId>
        <!-- artifactId>spring-ai-starter-model-openai</artifactId -->
        <artifactId>spring-ai-starter-model-ollama</artifactId>
    </dependency>
    ```
 - Update file `./spring-petclinic-genai-service/src/main/resources/application.yml` (under `spring.ai`)
    ```yaml
    # openai:
    #   api-key: ${OPENAI_API_KEY:demo}
    #   # Uncomment the following properties when using Azure OpenAI / Microsoft Foundry:
    #   # base-url: ${AZURE_OPENAI_ENDPOINT}
    #   # microsoft-foundry: true
    #   chat:
    #     temperature: 0.7
    #     model: gpt-4o-mini
    #     # microsoft-deployment-name: gpt-4o
    ## OLLAMA
    ollama:
      base-url: http://localhost:11434
      chat:
        options:
          model: qwen3.5:2b
          temperature: 0.99
    ```
 - Spring PetClinic Microservices
    - BUILD package
    ```bash
    ./KRISHNA/run_jars.sh BUILD
    ```
    - RUN App services
    ```bash
    ./KRISHNA/run_jars.sh START
    ```
    - STOP App services
    ```bash
    ./KRISHNA/run_jars.sh STOP
    ```
    - HEALTH, API DOCS, and SWAGGER CHECK App services
    ```bash
    ./KRISHNA/run_jars.sh CHECK
    ```
    - Individual checks (`HEALTH`, `APIDOCS`, `SWAGGER`)
    ```bash
    ./KRISHNA/run_jars.sh HEALTH
    ./KRISHNA/run_jars.sh APIDOCS
    ./KRISHNA/run_jars.sh SWAGGER
    ```

### Service URLs
#### Actuator Health
 - 1. Config Server url: <a href="http://localhost:8888/actuator/health" target="_new">http://localhost:8888/actuator/health</a>
 - 2. Discovery Server url: <a href="http://localhost:8761/actuator/health" target="_new">http://localhost:8761/actuator/health</a>
 - 3. Admin Server url: <a href="http://localhost:9090/actuator/health" target="_new">http://localhost:9090/actuator/health</a>
 - 4. UI or Api Gateway url: <a href="http://localhost:8080/actuator/health" target="_new">http://localhost:8080/actuator/health</a>
 - Services:
    - 5. Customers Service url: <a href="http://localhost:8081/actuator/health" target="_new">http://localhost:8081/actuator/health</a>
    - 6. Visits Service url: <a href="http://localhost:8082/actuator/health" target="_new">http://localhost:8082/actuator/health</a>
    - 7. Vets Service url: <a href="http://localhost:8083/actuator/health" target="_new">http://localhost:8083/actuator/health</a>
    - 8. GenAi Service url: <a href="http://localhost:8084/actuator/health" target="_new">http://localhost:8084/actuator/health</a>
#### API Docs
 - 1. Config Server url: <a href="http://localhost:8888/api-docs" target="_new">http://localhost:8888/api-docs</a>
 - 2. Discovery Server url: <a href="http://localhost:8761/api-docs" target="_new">http://localhost:8761/api-docs</a>
 - 3. Admin Server url: <a href="http://localhost:9090/api-docs" target="_new">http://localhost:9090/api-docs</a>
 - 4. UI or Api Gateway url: <a href="http://localhost:8080/api-docs" target="_new">http://localhost:8080/api-docs</a>
 - Services:
    - 5. Customers Service url: <a href="http://localhost:8081/api-docs" target="_new">http://localhost:8081/api-docs</a>
    - 6. Visits Service url: <a href="http://localhost:8082/api-docs" target="_new">http://localhost:8082/api-docs</a>
    - 7. Vets Service url: <a href="http://localhost:8083/api-docs" target="_new">http://localhost:8083/api-docs</a>
    - 8. GenAi Service url: <a href="http://localhost:8084/api-docs" target="_new">http://localhost:8084/api-docs</a>
#### Swagger UI
 - 1. Config Server url: <a href="http://localhost:8888/swagger-ui/index.html" target="_new">http://localhost:8888/swagger-ui/index.html</a>
 - 2. Discovery Server url: <a href="http://localhost:8761/swagger-ui/index.html" target="_new">http://localhost:8761/swagger-ui/index.html</a>
 - 3. Admin Server url: <a href="http://localhost:9090/swagger-ui/index.html" target="_new">http://localhost:9090/swagger-ui/index.html</a>
 - 4. UI or Api Gateway url: <a href="http://localhost:8080/swagger-ui/index.html" target="_new">http://localhost:8080/swagger-ui/index.html</a>
 - Services:
    - 5. Customers Service url: <a href="http://localhost:8081/swagger-ui/index.html" target="_new">http://localhost:8081/swagger-ui/index.html</a>
    - 6. Visits Service url: <a href="http://localhost:8082/swagger-ui/index.html" target="_new">http://localhost:8082/swagger-ui/index.html</a>
    - 7. Vets Service url: <a href="http://localhost:8083/swagger-ui/index.html" target="_new">http://localhost:8083/swagger-ui/index.html</a>
    - 8. GenAi Service url: <a href="http://localhost:8084/swagger-ui/index.html" target="_new">http://localhost:8084/swagger-ui/index.html</a>

## MCP for Spring PetClinic Microservices

### Architecture & Tech Stack
- **Spring Boot**: `4.2.1` (WebFlux reactive runtime)
- **Spring AI**: `2.1.1` (`spring-ai-starter-mcp-server-webflux`, MCP Java SDK `2.2.1`)
- **Java**: `25`
- **Protocol**: Modern MCP (`2026-07-28`) — stateless, HTTP POST-only endpoint at `/mcp`
- **Default Port**: `8070` (avoids colliding with the PetClinic API Gateway on `8080`)
- **Health Endpoint**: [http://localhost:8070/actuator/health](http://localhost:8070/actuator/health)

### Port & Service Mapping

| Port | Service | Endpoint / OpenAPI URL | MCP Exposure |
|------|---------|------------------------|--------------|
| `8070` | `spring-petclinic-mcp-server` | `/mcp`, `/actuator/health` | MCP Server endpoint |
| `11434` | Ollama (`qwen3.5:2b`) | `/api/tags`, `/api/chat` | Local LLM backend |
| `8081` | Customers Service | `http://localhost:8081/api-docs` | Dynamic tools (`customers_*`) |
| `8082` | Visits Service | `http://localhost:8082/api-docs` | Dynamic tools (`visits_*`) |
| `8083` | Vets Service | `http://localhost:8083/api-docs` | Dynamic tools (`vets_*`) |
| `8084` | GenAI Service | `http://localhost:8084/api-docs` | Dynamic tools (`genai_*`) |
| `8080` | API Gateway (Vue UI) | `http://localhost:8080/actuator/health` | Not currently registered (optional candidate for `/api/gateway/owners/{ownerId}`) |
| `8888` | Config Server | `http://localhost:8888/actuator/health` | Infrastructure only (health-checkable) |
| `8761` | Discovery Server (Eureka) | `http://localhost:8761/actuator/health` | Infrastructure only (health-checkable) |
| `9090` | Admin Server | `http://localhost:9090/actuator/health` | Infrastructure only (health-checkable) |

### Registered MCP Tools
- **Dynamic OpenAPI tools** (`McpToolRegistrationConfig` + `OpenApiToolParser`): Discovered at startup from every URL configured under `app.endpoints.services` (`customers`, `visits`, `vets`, `genai`). Each OpenAPI operation is exposed as `<service>_<operationId>` (or `<service>_<method>_<sanitizedPath>`).
- **Built-in reactive tools** (`ReactiveSystemTools`):
  - `get_current_time` — Returns the current local date and time in ISO format.
  - `check_endpoint_health` — Performs a non-blocking HTTP GET check on a URL and reports progress via `McpAsyncNotifier`.

> **Note:** Both methods in `ReactiveSystemTools` return `Mono<String>` and `check_endpoint_health` injects `McpAsyncNotifier`. Set `spring.ai.mcp.server.type: ASYNC` in `src/main/resources/application.yml` so Spring AI registers these reactive `@McpTool` methods (in `SYNC` mode they are silently filtered out).

### Configuration (`src/main/resources/application.yml`)

```yaml
server:
  port: ${SERVER_PORT:8070}

spring:
  application:
    name: mcp-for-spring-petclinic-microservices
  ai:
    mcp:
      server:
        name: spring-petclinic-mcp-server
        instructions: "MCP server exposing Spring PetClinic Microservices (customers, visits, vets, genai) and system health tools."
        version: 1.0.0
        protocol: MODERN
        type: ASYNC # Required for reactive Mono<String> @McpTool methods and McpAsyncNotifier
        modern:
          mcp-endpoint: /mcp

app:
  endpoints:
    ollama-url: http://localhost:11434
    services:
      customers: http://localhost:8081/api-docs
      visits: http://localhost:8082/api-docs
      vets: http://localhost:8083/api-docs
      genai: http://localhost:8084/api-docs
```

### Build, Run & Stop
Start the Spring PetClinic microservices (`8081`–`8084`) **before** starting the MCP server so startup OpenAPI discovery can fetch `/api-docs` from each service.

- **Build**
  ```bash
  mvn clean package
  # or: ./run.sh BUILD
  ```
- **Run on port `8070`**
  ```bash
  java -jar target/spring-petclinic-mcp-server-0.0.1-SNAPSHOT.jar --server.port=8070
  # or: mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8070
  ```
- **Helper script (`./run.sh`)**: Currently supports `BUILD` and `CHECK` in its `case` statement. `start()` and `stop()` are defined in the script but not yet wired into `START`/`STOP` handlers (and `CHECK` omits required Modern MCP headers and `params._meta`; see the Code Review Checklist below).

### Verify the Modern MCP Server (`2026-07-28`)
Modern MCP requests (`WebFluxMcpTransport` + `McpServer` in Spring AI `2.1.1` / MCP Java SDK `2.2.1`) require HTTP `POST`, `Mcp-Method` matching the JSON-RPC `method`, `MCP-Protocol-Version` matching `params._meta["io.modelcontextprotocol/protocolVersion"]`, and `params._meta["io.modelcontextprotocol/clientCapabilities"]`. Calls to `tools/call` also require an `Mcp-Name` header matching `params.name`.

- **Actuator Health**
  ```bash
  curl -i http://localhost:8070/actuator/health
  ```
- **Server Discovery (`server/discover`)**
  ```bash
  curl -X POST http://localhost:8070/mcp \
    -H "Content-Type: application/json" \
    -H "Accept: application/json, text/event-stream" \
    -H "Mcp-Method: server/discover" \
    -H "MCP-Protocol-Version: 2026-07-28" \
    -d '{
      "jsonrpc": "2.0",
      "id": 1,
      "method": "server/discover",
      "params": {
        "_meta": {
          "io.modelcontextprotocol/protocolVersion": "2026-07-28",
          "io.modelcontextprotocol/clientCapabilities": {}
        }
      }
    }'
  ```
- **List Tools (`tools/list`)**
  ```bash
  curl -X POST http://localhost:8070/mcp \
    -H "Content-Type: application/json" \
    -H "Accept: application/json, text/event-stream" \
    -H "Mcp-Method: tools/list" \
    -H "MCP-Protocol-Version: 2026-07-28" \
    -d '{
      "jsonrpc": "2.0",
      "id": 2,
      "method": "tools/list",
      "params": {
        "_meta": {
          "io.modelcontextprotocol/protocolVersion": "2026-07-28",
          "io.modelcontextprotocol/clientCapabilities": {}
        }
      }
    }'
  ```
- **Call a Tool (`tools/call`)**
  ```bash
  curl -X POST http://localhost:8070/mcp \
    -H "Content-Type: application/json" \
    -H "Accept: application/json, text/event-stream" \
    -H "Mcp-Method: tools/call" \
    -H "Mcp-Name: customers_findAll" \
    -H "MCP-Protocol-Version: 2026-07-28" \
    -d '{
      "jsonrpc": "2.0",
      "id": 3,
      "method": "tools/call",
      "params": {
        "name": "customers_findAll",
        "arguments": {},
        "_meta": {
          "io.modelcontextprotocol/protocolVersion": "2026-07-28",
          "io.modelcontextprotocol/clientCapabilities": {}
        }
      }
    }'
  ```
  (Replace `customers_findAll` in both `Mcp-Name` and `params.name` with `get_current_time` once `spring.ai.mcp.server.type` is set to `ASYNC`.)

### Code Review Checklist / Planned Improvements
- Switch `spring.ai.mcp.server.type` from `SYNC` to `ASYNC` so reactive `@McpTool` methods (`get_current_time`, `check_endpoint_health`) are registered.
- Set `server.port: ${SERVER_PORT:8070}` in `application.yml` to avoid colliding with API Gateway on `8080`.
- Parse OpenAPI specs with `ParseOptions` (`resolve=true`, `resolveFully=true`) and recursively convert `requestBody` and `array` parameter schemas (plus handle plain-string bodies like `genai` `POST /chatclient`).
- Fix path variable URL encoding, `Collection` query param expansion, double slashes, and safe error JSON / MCP `isError=true` signaling in `DynamicRestToolCallback`.
- Replace blocking `RestClient.create()` with an injected timeout-configured `WebClient.Builder` and support dynamic tool refresh (`InMemoryAsyncToolRepository` + `McpChangeFeed`).
- Restrict `check_endpoint_health` to configured PetClinic/Ollama hosts (SSRF mitigation) and use `.exchangeToMono(...)` to distinguish `503`/`4xx`/`5xx` from network failures.
- Fix `run.sh` (`START`/`STOP`/`ALL` handlers, safer `stop()`, Modern MCP headers and `params._meta`).
- Clean up unused Ollama beans (`AiAssistantService`, `OllamaHealthClient`) or expose them intentionally, inject Jackson 3 `JsonMapper`, and add `@McpResource`, `@McpPrompt`, and automated tests.

## References
 - <a href="https://modelcontextprotocol.io/specification" target="_new">Model Context Protocol (MCP) specification</a>
 - <a href="https://docs.spring.io/spring-ai/reference/mcp/server/modern.html" target="_new">Spring AI Modern MCP Server</a>
 - <a href="https://repo.maven.apache.org/maven2/" target="_new">Apache Maven repository</a>
 - <a href="https://repository.mulesoft.org/nexus/service/rest/repository/browse/releases/" target="_new">Mulesoft Maven repository</a>
 - <a href="https://repo1.maven.org/maven2/" target="_new">Maven Central repository</a>
