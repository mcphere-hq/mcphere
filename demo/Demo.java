package demo;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.*;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.Samples;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Demo {
    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        var store = new MemoryStore();
        if (args.length < 2) store.apply(Samples.releases());
        for (int i=1;i<args.length;i++) {
            try { store.apply(LocalFile.load(java.nio.file.Path.of(args[i]))); }
            catch (RuntimeException | IOException ex) {
                System.err.println("Invalid or unreadable local snapshot #" + i);
                System.exit(2);
            }
        }
        var catalog = new CatalogQuery(store, new AccessPolicy(false), new ProfileResolver(Clock.systemUTC(), "demo", Samples.verifications("demo")));
        serve(port, catalog);
    }

    static void serve(int port, CatalogQuery catalog) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port),32);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", x -> {
            try {
                route(x, catalog);
            } catch (CatalogQuery.Missing e) {
                json(x,404,Map.of("error","NOT_FOUND"));
            } catch (IllegalArgumentException ex) {
                json(x,400,Map.of("error","INVALID_INPUT"));
            } catch (RuntimeException ex) {
                json(x,500,Map.of("error","INTERNAL_ERROR"));
            } finally { x.close(); }
        });
        server.start();
        System.out.println("MCPHere 0.6.0 • offline • http://127.0.0.1:" + server.getAddress().getPort());
    }

    private static void route(HttpExchange x, CatalogQuery catalog) throws IOException {
        var headers = x.getRequestHeaders();
        var out = x.getResponseHeaders();
        out.set("Cache-Control","no-store");
        out.set("X-Content-Type-Options","nosniff");
        out.set("Content-Security-Policy","default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'");
        out.set("Referrer-Policy","no-referrer");
        String path = x.getRequestURI().getPath(), method = x.getRequestMethod();
        int port = x.getLocalAddress().getPort();
        var hosts = Set.of("127.0.0.1:" + port, "localhost:" + port);
        if (!hosts.contains(headers.getFirst("Host")) ||
                headers.getOrDefault("Origin",List.of()).stream().anyMatch(o -> !o.equals("http://" + headers.getFirst("Host")))) {
            json(x,403,Map.of("error","FORBIDDEN")); return;
        }
        if (path.equals("/mcp")) {
            if (!method.equals("POST")) { out.set("Allow","POST"); json(x,405,Map.of()); return; }
            if (!"application/json".equalsIgnoreCase(Objects.toString(headers.getFirst("Content-Type"),"").split(";")[0])) {
                json(x,415,Map.of()); return;
            }
            var version = headers.getFirst("MCP-Protocol-Version");
            if (version != null && !Set.of("2025-11-25","2025-06-18","2025-03-26").contains(version)) {
                json(x,400,Map.of("error","UNSUPPORTED_VERSION")); return;
            }
            var body = x.getRequestBody().readNBytes(65537);
            if (body.length > 65536) { json(x,413,Map.of()); return; }
            Object result = DemoMcp.handle(catalog, new String(body,UTF_8));
            if (result == null) x.sendResponseHeaders(202,-1);
            else json(x,200,result);
            return;
        }
        if (!method.equals("GET")) { out.set("Allow","GET"); json(x,405,Map.of()); return; }
        if (path.equals("/") || path.matches("/servers/[a-f0-9-]{36}")) {
            Query.from(params(x.getRequestURI().getRawQuery()));
            if (!path.equals("/")) catalog.server(path.substring(9));
            file(x,"/templates/index.html","text/html"); return;
        }
        if (path.equals("/favicon.ico") || path.equals("/apple-touch-icon.png")) {
            file(x, "/static" + path, path.endsWith(".png") ? "image/png" : "image/x-icon");
            return;
        }
        if (Set.of("/app.js","/style.css","/mark.svg").contains(path)) {
            file(x,"/static" + path,path.endsWith("js") ? "text/javascript" : path.endsWith("css") ? "text/css" : "image/svg+xml");
            return;
        }
        Map<String,String> p = params(x.getRequestURI().getRawQuery());
        if (path.equals("/actuator/health")) json(x,200,Map.of("status","UP"));
        else if (path.equals("/api/v1/servers")) json(x,200,catalog.search(Query.from(p)));
        else if (path.startsWith("/api/v1/servers/")) json(x,200,catalog.server(path.substring("/api/v1/servers/".length())));
        else if (path.equals("/api/v1/compare")) json(x,200,catalog.compare(List.of(p.getOrDefault("profiles","").split(",",-1))));
        else if (path.matches("/api/v1/profiles/[^/]+/review-draft")) json(x,200,catalog.reviewDraft(path.split("/")[4],p.get("updatedAt")));
        else if (path.matches("/api/v1/profiles/[^/]+/setup")) json(x,200,catalog.setup(path.split("/")[4],p.get("client"),p.get("updatedAt")));
        else json(x,404,Map.of("error","NOT_FOUND"));
    }

    private static Map<String,String> params(String raw) {
        var m = new LinkedHashMap<String,String>();
        if (raw != null && !raw.isBlank()) for (String item : raw.split("&")) {
            var kv = item.split("=",2);
            if (kv.length != 2 || m.put(URLDecoder.decode(kv[0],UTF_8),URLDecoder.decode(kv[1],UTF_8)) != null)
                throw new IllegalArgumentException();
        }
        return m;
    }
    private static void json(HttpExchange x, int status, Object obj) throws IOException {
        send(x,status,"application/json",WireJson.encode(obj).getBytes(UTF_8));
    }
    private static void file(HttpExchange x, String path, String mime) throws IOException {
        try (var in = Demo.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException(path);
            send(x,200,mime,in.readAllBytes());
        }
    }
    private static void send(HttpExchange x, int status, String mime, byte[] bytes) throws IOException {
        x.getResponseHeaders().set("Content-Type",mime.startsWith("image/") ? mime : mime + "; charset=utf-8");
        x.sendResponseHeaders(status,bytes.length);
        x.getResponseBody().write(bytes);
    }
}
