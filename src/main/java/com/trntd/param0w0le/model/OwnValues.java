package com.trntd.param0w0le.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Gia tri cai dat rieng cua mot API, tung scan mot. Luong scan doc trong luc nguoi dung doi. */
public final class OwnValues {

    private final Map<ScanKind, Map<String, Object>> values = new EnumMap<>(ScanKind.class);

    public OwnValues() {
        for (ScanKind k : ScanKind.values()) values.put(k, new ConcurrentHashMap<>());
    }

    /** Null neu API nay dung gia tri mac dinh. */
    public Object get(ScanKind k, String key) { return values.get(k).get(key); }

    public void put(ScanKind k, String key, Object v) { values.get(k).put(key, v); }

    public void remove(ScanKind k, String key) { values.get(k).remove(key); }

    public int count(ScanKind k) { return values.get(k).size(); }

    public int count() { return values.values().stream().mapToInt(Map::size).sum(); }

    /** Ban chup, sua sau do khong anh huong. Scan khong co gia tri rieng thi khong co mat. */
    public Map<ScanKind, Map<String, Object>> all() {
        Map<ScanKind, Map<String, Object>> out = new EnumMap<>(ScanKind.class);
        values.forEach((k, m) -> { if (!m.isEmpty()) out.put(k, Map.copyOf(m)); });
        return out;
    }

    public void replace(Map<ScanKind, Map<String, Object>> with) {
        values.forEach((k, m) -> {
            Map<String, Object> next = with.getOrDefault(k, Map.of());
            // khong xoa het roi ghi lai, vi luong scan co the dang doc giua chung
            m.keySet().retainAll(next.keySet());
            m.putAll(next);
        });
    }
}
