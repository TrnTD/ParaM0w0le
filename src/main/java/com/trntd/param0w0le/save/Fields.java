package com.trntd.param0w0le.save;

import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.Tag;
import com.trntd.param0w0le.util.Json;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Doc va ghi cac truong JSON don gian. Truong thieu thi tra ve gia tri rong, de ban luu cu van doc duoc. */
final class Fields {

    private final Map<String, Json.Node> map;

    Fields() { this(new LinkedHashMap<>()); }

    private Fields(Map<String, Json.Node> map) { this.map = map; }

    static Fields read(String text) {
        if (text != null && Json.parse(text) instanceof Json.Obj o) return new Fields(o.map());
        throw new IllegalArgumentException("Not a saved item");
    }

    Fields put(String key, Object value) {
        map.put(key, Json.text(String.valueOf(value)));
        return this;
    }

    Fields put(String key, List<Fields> items) {
        map.put(key, new Json.Arr(items.stream().map(f -> (Json.Node) new Json.Obj(f.map)).toList()));
        return this;
    }

    Fields put(Tag t) { return put("mark", t.mark().name()).put("note", t.note()); }

    String string(String key) { return map.get(key) instanceof Json.Str s ? s.value() : ""; }

    int whole(String key) { return (int) big(key); }

    long big(String key) {
        String t = string(key);
        return t.isEmpty() ? 0 : Long.parseLong(t);
    }

    boolean flag(String key) { return string(key).equals("true"); }

    List<Fields> list(String key) {
        if (!(map.get(key) instanceof Json.Arr a)) return List.of();
        return a.items().stream().filter(Json.Obj.class::isInstance).map(n -> new Fields(((Json.Obj) n).map())).toList();
    }

    void into(Tag t) {
        String name = string("mark");
        t.mark(Arrays.stream(Mark.values()).filter(m -> m.name().equals(name)).findFirst().orElse(Mark.NONE));
        t.note(string("note"));
    }

    @Override
    public String toString() { return Json.write(new Json.Obj(map)); }
}
