#!/usr/bin/env bash
arg="${1:-ALL}"

name="spring-petclinic-mcp-server" port=8070 
jar="target/${name}-0.0.1-SNAPSHOT.jar"


build(){
    echo ""
    echo " ============================================= "
    echo "Building the MCP for the Spring Petclinic microservices project..."
    mvn clean install # -DskipTests -q
}
start(){
    echo ""
    echo " ============================================= "
    echo " STARTING the MCP service on port ${port}"
    echo " ============================================= "
    nohup java -jar "${jar}" --server.port="${port}" > "./target/${name}.log" 2>&1 &
    # mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8070
    echo $! > "./target/${name}.pid"
}
stop(){
    echo ""
    echo " ============================================= "
    echo " STOPPING the MCP service on port ${port}"
    echo " ============================================= "
    kill $(cat "./target/${name}.pid") && kill -9 $(lsof -t -i:$port)
    
}
health(){
  echo ""
  echo " ============================================= "
  echo " MCP: Health"
  echo " ============================================= "


  curl -i http://localhost:${port}/actuator/health 

  # Server discovery
  curl -X POST http://localhost:${port}/mcp \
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

  # tools list
  curl -X POST http://localhost:${port}/mcp \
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

  # tools call
  curl -X POST http://localhost:${port}/mcp \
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

}
check_all(){
  health
}

# Normalize argument to uppercase
arg=$(printf '%s' "$arg" | tr '[:lower:]' '[:upper:]' | xargs)
echo "User Action: ${arg}"

case $arg in
  BUILD)
    build
    ;;
  ALL|START)
    build
    start
    check_all
    ;;
  STOP)
    stop
    ;;
  HEALTH|CHECK)
    check_all
    ;;
  *)
  echo "Usage: $0 <START|STOP|HEALTH|APIDOCS|SWAGGER|BUILD>"
  exit 1
  ;;
esac