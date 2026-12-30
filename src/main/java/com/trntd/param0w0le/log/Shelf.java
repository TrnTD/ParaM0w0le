package com.trntd.param0w0le.log;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Cac dong xep theo id, bo giua va tra lai duoc. Khong tu khoa, noi dung phai khoa. */
final class Shelf<T extends Numbered> {

    private final TreeMap<Integer, T> rows = new TreeMap<>();
    private int edit;

    /** Them dong moi nhat. */
    void add(T row) { rows.put(row.id(), row); }

    /** False neu dong nay van con. */
    boolean putBack(T row) {
        if (rows.putIfAbsent(row.id(), row) != null) return false;
        edit++;
        return true;
    }

    /** False neu dong nay khong con. */
    boolean take(T row) {
        if (rows.remove(row.id()) == null) return false;
        edit++;
        return true;
    }

    boolean has(T row) { return rows.containsKey(row.id()); }

    T oldest() { return rows.firstEntry().getValue(); }

    /** Null neu khong co dong nao. */
    T newest() { return rows.isEmpty() ? null : rows.lastEntry().getValue(); }

    boolean any(Predicate<T> ok) { return rows.values().stream().anyMatch(ok); }

    int size() { return rows.size(); }

    List<T> all() { return new ArrayList<>(rows.values()); }

    void clear() {
        rows.clear();
        edit++;
    }

    Journal.Changes<T> since(int id, int seenEdit) {
        return new Journal.Changes<>(edit, new ArrayList<>(rows.tailMap(id, false).values()), seenEdit == edit ? null : all());
    }
}
