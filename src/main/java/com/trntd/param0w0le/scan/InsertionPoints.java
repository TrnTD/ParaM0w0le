package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Json;
import com.trntd.param0w0le.util.Rand;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Liet ke cac param dang co trong request, theo cai dat "params: ...". */
public final class InsertionPoints {

    private InsertionPoints() { }

    public static List<InsertionPoint> of(Req r, Options o) {
        List<InsertionPoint> out = new ArrayList<>();
        if (r.http2()) {
            if (o.on("params: scheme")) out.add(scheme(r, ":scheme", "https", v -> v));
            if (o.on("params: scheme-host")) out.add(scheme(r, "host in :scheme", "", v -> "https://" + v + "/"));
            if (o.on("params: scheme-path")) out.add(scheme(r, "path in :scheme", "", v -> "https://" + r.service().host() + "/" + v));
        }
        if (o.on("params: xff")) out.add(new InsertionPoint("X-Forwarded-For", "header", "8.8.8.8", v -> r.withHeader("X-Forwarded-For", v)));
        if (o.on("params: rest")) addPath(r, out);
        if (o.on("params: query")) out.addAll(query(r));
        if (o.on("params: body")) out.addAll(body(r));
        if (o.on("params: cookie")) addCookies(r, out);
        if (o.on("params: dummy")) {
            String name = o.text("dummy param name");
            out.add(new InsertionPoint(name, "query param", "", v -> r.appendQuery(name + "=" + v)));
        }
        // coi moi param nhu nhau thi chi can kiem tra mot cai
        boolean once = o.on("use key") && !o.on("key input name");
        return once && out.size() > 1 ? out.subList(0, 1) : out;
    }

    private static InsertionPoint scheme(Req r, String name, String value, Function<String, String> wrap) {
        return new InsertionPoint(name, "HTTP/2 field", value, v -> r.withHeader(":scheme", wrap.apply(v)));
    }

    private static void addPath(Req r, List<InsertionPoint> out) {
        String path = r.path();
        int end = path.endsWith("/") ? path.length() - 1 : path.length();
        int from = path.lastIndexOf('/', end - 1) + 1;
        if (from <= 0 || from >= end) return;
        String rest = r.target().substring(end);
        out.add(new InsertionPoint("last path segment", "path", path.substring(from, end),
                v -> r.withTarget(path.substring(0, from) + v + rest)));
    }

    /** Them mot diem chen cho moi cap ten=gia tri trong chuoi dang a=1&b=2. */
    private static List<InsertionPoint> pairs(String text, String input, Function<String, Req> rebuild) {
        List<InsertionPoint> out = new ArrayList<>();
        int from = 0;
        while (from < text.length()) {
            int end = text.indexOf('&', from);
            if (end < 0) end = text.length();
            int eq = text.indexOf('=', from);
            if (eq > from && eq < end) {
                String before = text.substring(0, eq + 1);
                String after = text.substring(end);
                out.add(new InsertionPoint(text.substring(from, eq), input, text.substring(eq + 1, end),
                        v -> rebuild.apply(before + v + after)));
            }
            from = end + 1;
        }
        return out;
    }

    public static List<InsertionPoint> query(Req r) {
        return pairs(r.query(), "query param", q -> r.withTarget(r.path() + "?" + q));
    }

    public static List<InsertionPoint> body(Req r) {
        if (r.body().isEmpty()) return List.of();
        Json.Node json = Json.parse(r.body());
        if (json != null) {
            List<InsertionPoint> out = new ArrayList<>();
            leaves(r, json, "", out);
            return out;
        }
        String type = r.header("Content-Type");
        return type != null && type.toLowerCase().contains("urlencoded") ? pairs(r.body(), "body param", r::withBody) : List.of();
    }

    private static void leaves(Req r, Json.Node n, String name, List<InsertionPoint> out) {
        switch (n) {
            case Json.Obj o -> {
                for (Map.Entry<String, Json.Node> e : o.map().entrySet()) {
                    leaves(r, e.getValue(), name.isEmpty() ? e.getKey() : name + "." + e.getKey(), out);
                }
            }
            case Json.Arr a -> {
                for (int i = 0; i < a.items().size(); i++) leaves(r, a.items().get(i), name + "[" + i + "]", out);
            }
            case Json.Str s -> out.add(leaf(r, name, s.value(), s.start(), s.end(), ""));
            // so va true/false khong co dau nhay, phai them vao thi JSON moi con dung
            case Json.Lit l -> out.add(leaf(r, name, l.raw(), l.start(), l.end(), "\""));
        }
    }

    private static InsertionPoint leaf(Req r, String name, String value, int from, int to, String quote) {
        String b = r.body();
        return new InsertionPoint(name, "JSON field", value,
                v -> r.withBody(b.substring(0, from) + quote + v + quote + b.substring(to)));
    }

    private static void addCookies(Req r, List<InsertionPoint> out) {
        String all = r.header("Cookie");
        if (all == null) return;
        String[] parts = all.split(";\\s*");
        for (int i = 0; i < parts.length; i++) {
            int eq = parts[i].indexOf('=');
            if (eq <= 0) continue;
            int at = i;
            String name = parts[i].substring(0, eq);
            out.add(new InsertionPoint(name, "cookie", parts[i].substring(eq + 1), v -> {
                String[] copy = parts.clone();
                copy[at] = name + "=" + v;
                return r.withHeader("Cookie", String.join("; ", copy));
            }));
        }
    }

    /** Diem chen cho mot input vua do ra, dung cho cac buoc kiem tra tiep theo. */
    public static InsertionPoint marked(Req withMarker, String marker, String name, String input) {
        return new InsertionPoint(name, input, marker, v -> {
            Req r = Req.parse(withMarker.service(), withMarker.text().replace(marker, v));
            return r.body().isEmpty() ? r : r.withBody(r.body());
        });
    }

    public static String newMarker() { return Rand.token(); }
}
