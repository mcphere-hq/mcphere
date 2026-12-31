package demo;

import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;

/** Tiny bounded JSON codec for the loopback demo. The main build uses Jackson. */
final class WireJson {
    private final String s;
    private int pos;
    private WireJson(String s) { this.s = s; }
    static Object parse(String text) {
        var parser = new WireJson(text);
        var value = parser.read(0);
        parser.space();
        if (parser.pos != text.length()) throw new IllegalArgumentException();
        return value;
    }
    private void space() { while (pos < s.length() && " \r\n\t".indexOf(s.charAt(pos)) >= 0) pos++; }
    private boolean take(char ch) {
        space();
        if (pos == s.length() || s.charAt(pos) != ch) return false;
        pos++;
        return true;
    }
    private void expect(char ch) { if (!take(ch)) throw new IllegalArgumentException(); }
    private Object read(int depth) {
        if (depth > 20) throw new IllegalArgumentException();
        if (take('{')) {
            var map = new LinkedHashMap<String,Object>();
            if (take('}')) return map;
            do {
                String k = string();
                if (map.containsKey(k)) throw new IllegalArgumentException();
                expect(':');
                map.put(k, read(depth + 1));
            } while (take(','));
            expect('}');
            return map;
        }
        if (take('[')) {
            var list = new ArrayList<>();
            if (take(']')) return list;
            do { list.add(read(depth + 1)); } while (take(','));
            expect(']');
            return list;
        }
        if (s.charAt(pos) == '"') return string();
        int start = pos;
        while (pos < s.length() && ",}]\r\n\t ".indexOf(s.charAt(pos)) < 0) pos++;
        String token = s.substring(start,pos);
        return switch (token) {
            case "true" -> true;
            case "false" -> false;
            case "null" -> null;
            default -> {
                if (token.length() > 50 || !token.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([Ee][+-]?[0-9]+)?"))
                    throw new IllegalArgumentException();
                yield new BigDecimal(token);
            }
        };
    }
    private String string() {
        expect('"');
        var sb = new StringBuilder();
        while (pos < s.length()) {
            char c = s.charAt(pos++);
            if (c == '"') return sb.toString();
            if (c < 32) throw new IllegalArgumentException();
            if (c != '\\') { sb.append(c); continue; }
            c = s.charAt(pos++);
            if (c == 'u') {
                sb.append((char) Integer.parseInt(s.substring(pos,pos+4),16));
                pos += 4;
            } else {
                int i = "\"\\/bfnrt".indexOf(c);
                if (i < 0) throw new IllegalArgumentException();
                sb.append("\"\\/\b\f\n\r\t".charAt(i));
            }
        }
        throw new IllegalArgumentException();
    }

    static String encode(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof Boolean || obj instanceof Number) return obj.toString();
        if (obj instanceof Map<?,?> m) {
            var result = new StringJoiner(",","{","}");
            m.forEach((k,v) -> result.add(encode(k.toString()) + ":" + encode(v)));
            return result.toString();
        }
        if (obj instanceof Collection<?> list) {
            var result = new StringJoiner(",","[","]");
            list.forEach(v -> result.add(encode(v)));
            return result.toString();
        }
        if (obj instanceof Record r) {
            var props = new LinkedHashMap<String,Object>();
            try {
                for (RecordComponent c : r.getClass().getRecordComponents())
                    props.put(c.getName(), c.getAccessor().invoke(r));
            } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
            return encode(props);
        }
        var sb = new StringBuilder("\"");
        for (char c : obj.toString().toCharArray()) {
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 32) sb.append("\\u%04x".formatted((int)c));
            else sb.append(c);
        }
        return sb.append('"').toString();
    }
}
