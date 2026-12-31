FROM node:22-slim
RUN npm install -g --ignore-scripts --no-audit --no-fund @modelcontextprotocol/server-filesystem@2.6.0
USER 65534:65534
ENTRYPOINT ["mcp-server-filesystem","/fixture"]
