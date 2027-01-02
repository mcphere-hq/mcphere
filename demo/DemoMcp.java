package demo;

import java.util.*;
import ru.mcphere.discovery.*;

/** Restricted 2025-11-25 JSON response transport for offline checks. No external calls. */
final class DemoMcp {
    private static final String VERSION = "2025-11-25";
    private static final List<Map<String,Object>> TOOLS = List.of(
        tool("search_servers","Find profiles. Set cursor=start, then pass nextCursor with unchanged filters and limit. Omit offset. Use group=server for one match per server. Use access=read-only for the strict read filter.",
            List.of("q","access","client","transport","auth","verified","limit","offset","group","serverId","profileId","declaration","cursor"), List.of()),
        tool("get_server","Read the server by UUID.",List.of("id"),List.of("id")),
        tool("compare_profiles","Compare two or three comma-separated profile IDs.",List.of("profiles"),List.of("profiles")),
        tool("get_setup","Choose vscode, claude-code or codex. FORMAT_ONLY does not verify the selected client. Use updatedAt from the selected profile. Refresh on REFRESH_REQUIRED.",List.of("id","client","updatedAt"),List.of("id","client"))
    );

    static Map<String,Object> tool(String name, String description, List<String> keys, List<String> required) {
        var fields = new LinkedHashMap<String,Object>();
        for (var k : keys) fields.put(k,Map.of("type",switch(k) {
            case "verified" -> "boolean";
            case "limit","offset" -> "integer";
            default -> "string";
        }));
        return Map.of("name",name,"description",description,"inputSchema",
                Map.of("type","object","properties",fields,"required",required,"additionalProperties",false),
                "annotations",Map.of("readOnlyHint",true,"destructiveHint",false,"openWorldHint",false));
    }

    private static Map<String,Object> error(Object id, int code, String message) {
        var data = new LinkedHashMap<String,Object>();
        data.put("jsonrpc","2.0");
        data.put("id",id);
        data.put("error", Map.of("code",code,"message",message));
        return data;
    }

    static Object handle(CatalogQuery catalog, String body) {
        Object input;
        try { input = WireJson.parse(body); }
        catch (RuntimeException ex) { return error(null,-32700,"Parse error"); }
        if (!(input instanceof Map<?,?> obj) || !"2.0".equals(obj.get("jsonrpc"))
                || !(obj.get("method") instanceof String method)) return error(null,-32600,"Invalid request");
        Object id = obj.get("id");
        if (id == null && method.startsWith("notifications/")) return null;
        if (!(id instanceof Number || id instanceof String)) return error(null,-32600,"Invalid request");
        Object result;
        switch (method) {
            case "initialize" -> {
                String proposed = obj.get("params") instanceof Map<?,?> p ? String.valueOf(p.get("protocolVersion")) : "";
                result = Map.of("protocolVersion", List.of("2025-03-26","2025-06-18",VERSION).contains(proposed)
                                ? proposed : VERSION, "capabilities",Map.of("tools", Map.of("listChanged",false)),
                        "serverInfo",Map.of("name","mcphere-demo","version","0.7.0"));
            }
            case "ping" -> result = Map.of();
            case "tools/list" -> result = Map.of("tools",TOOLS);
            case "tools/call" -> {
                if (!(obj.get("params") instanceof Map<?,?> params) || !(params.get("name") instanceof String name))
                    return error(id,-32602,"Invalid params");
                var spec = TOOLS.stream().filter(t -> t.get("name").equals(name)).findFirst();
                if (spec.isEmpty()) return error(id,-32602,"Unknown tool");
                var schema = (Map<?,?>)spec.get().get("inputSchema");
                var fields = (Map<?,?>)schema.get("properties");
                var args = params.get("arguments") == null ? Map.of() : params.get("arguments");
                if (!(args instanceof Map<?,?> raw) || !raw.keySet().containsAll((List<?>)schema.get("required")))
                    return error(id,-32602,"Invalid arguments");
                var a = new LinkedHashMap<String,String>();
                for (var el : raw.entrySet()) {
                    if (!(fields.get(el.getKey()) instanceof Map<?,?> prop)) return error(id,-32602,"Unknown argument");
                    boolean ok = switch (prop.get("type").toString()) {
                        case "integer" -> el.getValue() instanceof Number;
                        case "boolean" -> el.getValue() instanceof Boolean;
                        default -> el.getValue() instanceof String;
                    };
                    if (!ok) return error(id,-32602,"Invalid argument type");
                    a.put(el.getKey().toString(),el.getValue().toString());
                }
                try {
                    Object data = switch (name) {
                        case "search_servers" -> catalog.search(a);
                        case "get_server" -> catalog.server(a.get("id"));
                        case "compare_profiles" -> catalog.compare(List.of(a.get("profiles").split(",",-1)));
                        case "get_setup" -> catalog.setup(a.get("id"),a.get("client"),a.get("updatedAt"));
                        default -> throw new IllegalArgumentException();
                    };
                    result = Map.of("content",List.of(Map.of("type","text","text",WireJson.encode(data))),
                            "structuredContent",data,"isError",false);
                } catch (CatalogQuery.Missing | IllegalArgumentException ex) {
                    result = Map.of("isError",true,"content",List.of(Map.of("type","text","text",
                            ex instanceof CatalogQuery.Missing ? "NOT_FOUND" : "INVALID_INPUT")));
                }
            }
            default -> { return error(id,-32601,"Method not found"); }
        }
        return Map.of("jsonrpc","2.0","id",id,"result",result);
    }
}
