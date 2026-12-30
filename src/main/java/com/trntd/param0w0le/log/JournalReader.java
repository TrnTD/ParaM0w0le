package com.trntd.param0w0le.log;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** Doc nhat ky tung nhip: chi dua ra dong chua thay hoac vua duoc tra lai, va biet dong nao da bi bo. */
public final class JournalReader<T extends Numbered> {

    /** lost = true neu co dong da thay ma nay khong con. */
    public record News<T>(List<T> fresh, boolean lost) { }

    private final Journal<T> from;
    private BitSet known = new BitSet();
    private int seen;
    private int edit = -1;

    public JournalReader(Journal<T> from) { this.from = from; }

    public News<T> next() {
        Journal.Changes<T> c = from.since(seen, edit);
        edit = c.edit();
        if (!c.added().isEmpty()) seen = c.added().get(c.added().size() - 1).id();
        if (c.all() == null) {
            for (T r : c.added()) known.set(r.id());
            return new News<>(c.added(), false);
        }
        BitSet now = new BitSet(seen + 1);
        List<T> fresh = new ArrayList<>();
        for (T r : c.all()) {
            now.set(r.id());
            if (!known.get(r.id())) fresh.add(r);
        }
        known.andNot(now);
        boolean lost = !known.isEmpty();
        known = now;
        return new News<>(fresh, lost);
    }

    /** Dong nay da doc va den lan doc cuoi van con. */
    public boolean knows(T row) { return known.get(row.id()); }

    /** Lan sau doc lai tu dau. */
    public void reset() {
        known = new BitSet();
        seen = 0;
        edit = -1;
    }
}
