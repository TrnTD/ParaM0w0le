package com.trntd.param0w0le.diff;

import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.util.Json;
import com.trntd.param0w0le.util.Text;
import com.trntd.param0w0le.util.XmlSpot;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/** Rut mot response thanh vai dac diem de so sanh. Ten dac diem dung lam khoa. */
final class Traits {

    static final String STATUS = "status code";
    static final String HEADERS = "number of headers";
    static final String LINES = "number of lines";
    static final String SPACES = "number of spaces";
    static final String START = "start of the body";
    static final String JSON_KEYS = "JSON keys";
    static final String XML_TAGS = "XML elements";
    static final String MARKER = "marker value";
    static final String WORD = "text ";

    private static final String[] WORDS = {"\",\"", "true", "false", "\"\"", "[]", "</html>", "error", "exception",
            "invalid", "warning", "stack", "sql syntax", "divisor", "divide", "ora-", "division", "infinity", "<script", "<div"};

    private Traits() { }

    static Map<String, Object> of(Resp r, String canary) {
        Map<String, Object> m = new LinkedHashMap<>();
        String body = r.body().toLowerCase(Locale.ROOT);
        String all = r.head().toLowerCase(Locale.ROOT) + "\n" + body;
        m.put(STATUS, r.status());
        m.put(HEADERS, r.headerLines().size());
        m.put(LINES, Text.count(body, '\n'));
        m.put(SPACES, Text.count(body, ' '));
        m.put(START, start(body));
        m.put(JSON_KEYS, jsonKeys(r.body()));
        m.put(XML_TAGS, xmlTags(body));
        if (!canary.isEmpty()) m.put(MARKER, Text.count(all, canary.toLowerCase(Locale.ROOT)));
        for (String w : WORDS) m.put(WORD + w, Text.count(all, w));
        return m;
    }

    private static String start(String body) {
        String b = body.stripLeading();
        if (b.isEmpty()) return "";
        if (b.charAt(0) != '<') return b.substring(0, 1).matches("[a-z0-9]") ? "text" : b.substring(0, 1);
        int end = 1;
        while (end < b.length() && end < 20 && " >\n\r\t".indexOf(b.charAt(end)) < 0) end++;
        return b.substring(0, end);
    }

    /** Tap ten khoa JSON. Param Miner khong co, them vao vi API hay chi khac nhau dung mot khoa. */
    private static String jsonKeys(String body) {
        Json.Node n = Json.parse(body);
        if (n == null) return "";
        TreeSet<String> keys = new TreeSet<>();
        collect(n, keys);
        return String.join(",", keys);
    }

    /** Nhu tren nhung cho XML. Trang HTML thi khong xet, vi hay thay doi vat. */
    private static String xmlTags(String body) {
        String b = body.stripLeading();
        if (!b.startsWith("<") || b.startsWith("<!doctype html") || b.startsWith("<html")) return "";
        XmlSpot x = XmlSpot.of(b);
        return x == null ? "" : String.join(",", new TreeSet<>(x.names()));
    }

    private static void collect(Json.Node n, TreeSet<String> keys) {
        if (n instanceof Json.Obj o) {
            o.map().forEach((k, v) -> { keys.add(k); collect(v, keys); });
        } else if (n instanceof Json.Arr a) {
            a.items().forEach(x -> collect(x, keys));
        }
    }
}
