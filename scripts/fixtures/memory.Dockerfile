FROM node:22-slim
RUN npm install -g --ignore-scripts --no-audit --no-fund @modelcontextprotocol/server-memory@2.2.4
ENV MEMORY_FILE_PATH=/fixture/graph.jsonl
USER 65534:65534
ENTRYPOINT ["mcp-server-memory"]
