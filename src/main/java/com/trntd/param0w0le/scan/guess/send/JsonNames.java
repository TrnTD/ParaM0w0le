package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.KeyPath;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.util.Json;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Them khoa vao body JSON, ke ca khoa long nhau. */
final class JsonNames implements NameSender {

    private static final int MAX_INDEX = 20;

    private final Req base;
    private final Marker marker;
    private final String prefix;

    JsonNames(Req base, Marker marker, boolean nest) {
        this.base = base;
        this.marker = marker;
        this.prefix = nest ? busiestObject(Json.parse(base.body())) : null;
    }

    /** Ten object con co nhieu khoa nhat, noi de co ten an nhat. */
    private static String busiestObject(Json.Node root) {
        if (!(root instanceof Json.Obj o)) return null;
        String best = null;
        int max = 0;
        for (Map.Entry<String, Json.Node> e : o.map().entrySet()) {
            if (e.getValue() instanceof Json.Obj child && child.map().size() > max) {
                max = child.map().size();
                best = e.getKey();
            }
        }
        return best;
    }

    @Override
    public Req build(List<String> names) {
        Json.Node root = Json.parse(base.body());
        for (String entry : names) {
            String path = Marker.nameOf(entry);
            if (prefix != null && !path.contains(":")) path = prefix + ":" + path;
            put(root, path.split(":"), value(entry));
        }
        return base.withBody(Json.write(root));
    }

    private Json.Node value(String entry) {
        String v = marker.value(entry);
        boolean literal = entry.contains("~") && v.matches("true|false|0|1");
        return literal ? new Json.Lit(v, -1, -1) : Json.text(v);
    }

    /** Di theo duong dan, tao cac nut con thieu. Gap nut khac kieu thi bo qua ten nay. */
    private static void put(Json.Node node, String[] parts, Json.Node value) {
        Json.Node at = node;
        for (int i = 0; i < parts.length; i++) {
            boolean end = i == parts.length - 1;
            int index = KeyPath.index(parts[i]);
            Json.Node next = end ? value : KeyPath.index(parts[i + 1]) >= 0
                    ? new Json.Arr(new java.util.ArrayList<>()) : new Json.Obj(new HashMap<>());
            if (at instanceof Json.Obj o && index < 0) {
                if (end) o.map().put(parts[i], value); else o.map().putIfAbsent(parts[i], next);
                at = o.map().get(parts[i]);
            } else if (at instanceof Json.Arr a && index >= 0 && index <= MAX_INDEX) {
                while (a.items().size() < index) a.items().add(Json.text(""));
                if (a.items().size() == index) a.items().add(next); else if (end) a.items().set(index, value);
                at = a.items().get(index);
            } else {
                return;
            }
        }
    }
}
