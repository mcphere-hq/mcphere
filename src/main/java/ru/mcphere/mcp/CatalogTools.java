package ru.mcphere.mcp;

import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import ru.mcphere.discovery.*;
import ru.mcphere.configuration.Setup;

@Component
public class CatalogTools {
    private final CatalogQuery catalog;
    public CatalogTools(CatalogQuery catalog) { this.catalog=catalog; }

    @McpTool(name="search_servers", description="Search public catalog metadata by task or tool. No connections are made.",
            annotations=@McpTool.McpAnnotations(readOnlyHint=true,destructiveHint=false,openWorldHint=false))
    public CatalogQuery.Results search(
            @McpToolParam(description="Task in Russian or English",required=false) String q,
            @McpToolParam(description="read-only, write or unknown",required=false) String access,
            @McpToolParam(description="Client identifier",required=false) String client,
            @McpToolParam(description="http, stdio, sse or unknown",required=false) String transport,
            @McpToolParam(description="none, oauth, token or unknown",required=false) String auth,
            @McpToolParam(description="Only current, tested profiles",required=false) Boolean verified,
            @McpToolParam(description="From 1 to 50, default 20",required=false) Integer limit,
            @McpToolParam(description="From 0 to 10000",required=false) Integer offset,
            @McpToolParam(description="profile (default) or server for one best matching profile per server",required=false) String group,
            @McpToolParam(description="Restrict to a server UUID",required=false) String serverId,
            @McpToolParam(description="Restrict to an exact profile ID",required=false) String profileId,
            @McpToolParam(description="Publisher declarations: secret, required-secret, github or package. Not proof of permissions.",required=false) String declaration,
            @McpToolParam(description="Use start for stable pages, then repeat all filters and limit with nextCursor. Omit offset.",required=false) String cursor) {
        if (cursor != null && offset != null) throw new IllegalArgumentException("Mixed pagination");
        return catalog.search(new Query(q,access,client,transport,auth,Boolean.TRUE.equals(verified),
                limit == null ? 20 : limit, offset == null ? 0 : offset, group, serverId, profileId, declaration),cursor);
    }

    @McpTool(name="get_server",description="Inspect versions and evidence for a server UUID.",
            annotations=@McpTool.McpAnnotations(readOnlyHint=true,destructiveHint=false,openWorldHint=false))
    public CatalogQuery.Card server(@McpToolParam(description="Server UUID",required=true) String id) {
        return catalog.server(id);
    }

    @McpTool(name="compare_profiles",description="Compare permissions with the first profile as baseline.",
            annotations=@McpTool.McpAnnotations(readOnlyHint=true,destructiveHint=false,openWorldHint=false))
    public CatalogQuery.Comparison compare(
            @McpToolParam(description="Two or three comma-separated profile IDs",required=true) String profiles) {
        return catalog.compare(List.of(profiles.split(",",-1)));
    }

    @McpTool(name="get_setup",description="Read setup instructions. Never execute commands or send credentials.",
            annotations=@McpTool.McpAnnotations(readOnlyHint=true,destructiveHint=false,openWorldHint=false))
    public Setup setup(@McpToolParam(description="Profile ID",required=true) String id,
                       @McpToolParam(description="Output format: vscode, claude-code or codex. FORMAT_ONLY does not verify the selected client.",required=true) String client,
                       @McpToolParam(description="Exact updatedAt from the selected profile. Refresh on REFRESH_REQUIRED.",
                               required=false) String updatedAt) {
        return catalog.setup(id, client, updatedAt);
    }
}
