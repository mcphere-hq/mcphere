package demo;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import ru.mcphere.catalog.*;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.catalog.Release.*;

/** Load an operator-supplied snapshot on startup. There is no upload route. */
final class LocalFile {
    static List<Release> load(Path file) throws IOException {
        if (Files.size(file) > 16_000_000) throw new IllegalArgumentException("Snapshot too large");
        var root=fields(WireJson.parse(Files.readString(file)),"formatVersion","releases");
        if (!BigDecimal.ONE.equals(root.get("formatVersion"))) throw new IllegalArgumentException("Need format 1");
        var releases = new ArrayList<Release>();
        for (Object value : array(root,"releases")) {
            var r=fields(value,"source","name","version","status","updatedAt","profiles");
            if (!"LOCAL".equals(r.get("source"))) throw new IllegalArgumentException("Expected LOCAL");
            var profiles=new ArrayList<Profile>();
            for (Object obj : array(r,"profiles")) {
                var p=fields(obj,"id","title","description","category","transport","target","auth","client",
                        "clientVersion","tools","requires","evidence","reference","checkedAt","validUntil");
                var tools=new TreeMap<String,Action>();
                if (!(p.get("tools") instanceof Map<?,?> actions)) throw new IllegalArgumentException("Expected tools");
                actions.forEach((key,action)->tools.put((String)key,Action.valueOf((String)action)));
                profiles.add(new Profile(str(p,"id"),str(p,"title"),str(p,"description"),str(p,"category"),
                        Transport.valueOf(str(p,"transport")),str(p,"target"),Auth.valueOf(str(p,"auth")),
                        str(p,"client"),str(p,"clientVersion"),tools,array(p,"requires").stream().map(String.class::cast).toList(),
                        Evidence.valueOf(str(p,"evidence")),str(p,"reference"),LocalDate.parse(str(p,"checkedAt")),
                        p.get("validUntil")==null ? null : LocalDate.parse(str(p,"validUntil"))));
            }
            releases.add(new Release(Source.LOCAL,str(r,"name"),str(r,"version"),Instant.parse(str(r,"updatedAt")),
                    Status.valueOf(str(r,"status")),profiles));
        }
        return new CatalogImport.Snapshot(1,releases).releases();
    }
    private static String str(Map<?,?> obj, String key) {
        if (obj.get(key) instanceof String s) return s;
        throw new IllegalArgumentException("Expected a string: " + key);
    }
    private static Map<?,?> fields(Object value, String... required) {
        if (value instanceof Map<?,?> m && m.keySet().equals(Set.of(required))) return m;
        throw new IllegalArgumentException("Wrong snapshot fields");
    }
    private static List<?> array(Map<?,?> obj, String key) {
        if (obj.get(key) instanceof List<?> list) return list;
        throw new IllegalArgumentException("Expected a list: " + key);
    }
}
