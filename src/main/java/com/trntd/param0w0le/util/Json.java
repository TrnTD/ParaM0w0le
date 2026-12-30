package com.trntd.param0w0le.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bo doc JSON nho gon. Giu thu tu khoa va vi tri tung gia tri trong van ban goc. */
public final class Json {

    /** Mot gia tri trong cay. start/end la vi tri trong van ban goc, khong tinh dau nhay. */
    public sealed interface Node permits Obj, Arr, Str, Lit { }
    public record Obj(Map<String, Node> map) implements Node { }
    public record Arr(List<Node> items) implements Node { }
    public record Str(String value, int start, int end) implements Node { }
    /** So, true, false hoac null. */
    public record Lit(String raw, int start, int end) implements Node { }

    private static final int MAX_DEPTH = 200;

    private final String s;
    private int i;

    private Json(String s) { this.s = s; }

    /** Tra ve null neu khong phai JSON dang object hoac array. */
    public static Node parse(String text) {
        String t = text.strip();
        if (!t.startsWith("{") && !t.startsWith("[")) return null;
        try {
            Json p = new Json(text);
            Node n = p.value(0);
            p.space();
            return p.i == text.length() ? n : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Str text(String v) { return new Str(v, -1, -1); }

    private void space() { while (i < s.length() && s.charAt(i) <= ' ') i++; }

    private void expect(char c) {
        if (s.charAt(i++) != c) throw new IllegalArgumentException("expected " + c);
    }

    private Node value(int depth) {
        if (depth > MAX_DEPTH) throw new IllegalArgumentException("too deep");
        space();
        char c = s.charAt(i);
        if (c == '{') return object(depth);
        if (c == '[') return array(depth);
        if (c == '"') {
            int from = i + 1;
            String v = string();
            return new Str(v, from, i - 1);
        }
        int from = i;
        while (i < s.length() && ",]} \t\r\n".indexOf(s.charAt(i)) < 0) i++;
        String raw = s.substring(from, i);
        if (!raw.matches("true|false|null|-?[0-9.eE+-]+")) throw new IllegalArgumentException(raw);
        return new Lit(raw, from, i);
    }

    private Obj object(int depth) {
        Map<String, Node> m = new LinkedHashMap<>();
        expect('{');
        space();
        if (s.charAt(i) == '}') { i++; return new Obj(m); }
        while (true) {
            space();
            String k = string();
            space();
            expect(':');
            m.put(k, value(depth + 1));
            space();
            if (s.charAt(i++) == '}') return new Obj(m);
            if (s.charAt(i - 1) != ',') throw new IllegalArgumentException("object");
        }
    }

    private Arr array(int depth) {
        List<Node> l = new ArrayList<>();
        expect('[');
        space();
        if (s.charAt(i) == ']') { i++; return new Arr(l); }
        while (true) {
            l.add(value(depth + 1));
            space();
            if (s.charAt(i++) == ']') return new Arr(l);
            if (s.charAt(i - 1) != ',') throw new IllegalArgumentException("array");
        }
    }

    private String string() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c != '\\') { sb.append(c); continue; }
            char e = s.charAt(i++);
            switch (e) {
                case 'n' -> sb.append('\n');
                case 't' -> sb.append('\t');
                case 'r' -> sb.append('\r');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> { sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                default -> sb.append(e);
            }
        }
    }

    public static String write(Node n) {
        StringBuilder sb = new StringBuilder();
        write(n, sb);
        return sb.toString();
    }

    private static void write(Node n, StringBuilder sb) {
        switch (n) {
            case Obj o -> {
                sb.append('{');
                String sep = "";
                for (Map.Entry<String, Node> e : o.map().entrySet()) {
                    sb.append(sep);
                    quote(e.getKey(), sb);
                    sb.append(':');
                    write(e.getValue(), sb);
                    sep = ",";
                }
                sb.append('}');
            }
            case Arr a -> {
                sb.append('[');
                String sep = "";
                for (Node x : a.items()) { sb.append(sep); write(x, sb); sep = ","; }
                sb.append(']');
            }
            case Str t -> quote(t.value(), sb);
            case Lit l -> sb.append(l.raw());
        }
    }

    private static void quote(String v, StringBuilder sb) {
        sb.append('"');
        for (int k = 0; k < v.length(); k++) {
            char c = v.charAt(k);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }
}
