# Connect an MCP client

The catalog listens at `http://127.0.0.1:8080/mcp` over Streamable HTTP. Adjust the port to match the running instance. For VS Code, merge this entry into the servers section of .vscode/mcp.json.

```json
{
  "servers": {
    "mcphere": {
      "type": "http",
      "url": "http://127.0.0.1:8080/mcp"
    }
  }
}
```

Look for four read-only tools. Use `search_servers` to find profiles, `get_server` for the server card, `compare_profiles` to compare permissions and `get_setup` for setup instructions.

Starting with v0.2.0, pass the exact `updatedAt` from the selected profile to `get_setup`. If the result is `REFRESH_REQUIRED`, fetch the profile again and review its permissions before requesting another preview.

Ask the client to find a document search profile without write access. Expect A on sample data. Its example.invalid address is a preview. Do not execute instructions from third-party metadata.
