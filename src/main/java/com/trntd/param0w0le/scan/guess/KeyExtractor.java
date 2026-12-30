package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.util.Json;
import com.trntd.param0w0le.util.Text;
import com.trntd.param0w0le.util.XmlSpot;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lay ten co the dung lam param tu request va response. */
public final class KeyExtractor {

    private static final Pattern LINK = Pattern.compile("<a\\s[^>]*?href\\s*=\\s*[\"']?[^\"'>\\s?]*\\?([^\"'>\\s#]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern FIELD = Pattern.compile("<(?:input|select|textarea)\\s([^>]*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern NAME = Pattern.compile("\\bname\\s*=\\s*[\"']?([^\"'>\\s]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern VALUE = Pattern.compile("\\bvalue\\s*=\\s*[\"']?([^\"'>\\s]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCRIPT_KEY = Pattern.compile("\"([a-zA-Z0-9_]+)\":");

    private KeyExtractor() { }

    public static List<String> fromResponse(Resp r) { return fromResponse(r, Map.of()); }

    /** known: ten da co trong request va vi tri cha cua no, de dat ten moi dung cho long nhau. */
    public static List<String> fromResponse(Resp r, Map<String, String> known) {
        Json.Node json = Json.parse(r.body());
        return json != null ? fromJson(json, known) : fromHtml(r.body());
    }

    static List<String> fromJson(Json.Node n, Map<String, String> known) {
        Set<String> out = new LinkedHashSet<>();
        walk(n, null, known, out);
        return new ArrayList<>(out);
    }

    private static void walk(Json.Node n, String prefix, Map<String, String> known, Set<String> out) {
        switch (n) {
            case Json.Obj o -> {
                String p = prefix;
                for (String key : o.map().keySet()) {
                    String place = known.get(key);
                    if (place != null) {
                        p = place.isEmpty() ? null : place;
                        break;
                    }
                }
                for (Map.Entry<String, Json.Node> e : o.map().entrySet()) {
                    walk(e.getValue(), p == null ? e.getKey() : p + ":" + e.getKey(), known, out);
                }
                if (p != null) out.add(p);
            }
            case Json.Arr a -> {
                // cac phan tu trong mang thuong giong nhau, xem vai cai dau la du
                for (int i = 0; i < Math.min(3, a.items().size()); i++) {
                    walk(a.items().get(i), prefix == null ? "[" + i + "]" : prefix + ":[" + i + "]", known, out);
                }
            }
            case Json.Str s -> addLeaf(prefix, s.value(), out);
            case Json.Lit l -> addLeaf(prefix, l.raw(), out);
        }
    }

    private static void addLeaf(String prefix, String value, Set<String> out) {
        if (prefix != null) out.add(Marker.flippable(value) ? prefix + "~" + value : prefix);
    }

    static List<String> fromHtml(String body) {
        Set<String> out = new LinkedHashSet<>();
        Matcher link = LINK.matcher(body);
        while (link.find()) {
            for (String pair : link.group(1).replace("&amp;", "&").split("&")) {
                String[] kv = pair.split("=", 2);
                if (!kv[0].isEmpty()) out.add(kv.length > 1 && Marker.flippable(kv[1]) ? kv[0] + "~" + kv[1] : kv[0]);
            }
        }
        Matcher field = FIELD.matcher(body);
        while (field.find()) {
            Matcher name = NAME.matcher(field.group(1));
            if (!name.find()) continue;
            Matcher value = VALUE.matcher(field.group(1));
            boolean flip = value.find() && Marker.flippable(value.group(1));
            out.add(flip ? name.group(1) + "~" + value.group(1) : name.group(1));
        }
        Matcher key = SCRIPT_KEY.matcher(body);
        while (key.find()) out.add(key.group(1));
        return new ArrayList<>(out);
    }

    /** Ten cac param da co san trong request, khong can do lai. */
    public static List<String> names(Req r, InputType type) {
        List<String> out = new ArrayList<>();
        switch (type) {
            case HEADER -> { }
            case COOKIE -> {
                String c = r.header("Cookie");
                if (c != null) for (String p : c.split(";\\s*")) out.add(p.split("=", 2)[0]);
            }
            case XML -> {
                addPairs(r.query(), out);
                out.addAll(XmlSpot.of(r.body()).names());
            }
            default -> {
                addPairs(r.query(), out);
                Json.Node json = Json.parse(r.body());
                if (json != null) fromJson(json, Map.of()).forEach(k -> out.add(Marker.nameOf(k)));
                else if (r.body().length() < 100_000 && type != InputType.MULTIPART) addPairs(r.body(), out);
            }
        }
        return out;
    }

    private static void addPairs(String text, List<String> out) {
        for (String p : text.split("&")) {
            String n = p.split("=", 2)[0];
            if (!n.isEmpty()) out.add(KeyPath.fromBrackets(Text.decodeUrl(n)));
        }
    }

    public static Set<String> words(String text) {
        Set<String> out = new LinkedHashSet<>();
        for (String w : text.split("[^.a-zA-Z0-9_-]+")) if (!w.isEmpty()) out.add(w);
        for (String w : text.split("[^a-zA-Z0-9]+")) if (!w.isEmpty()) out.add(w);
        return out;
    }
}
