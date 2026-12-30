package com.trntd.param0w0le.diff;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Tap so do (thoi gian, do dai...). Hai tap coi la giong nhau khi khoang thap cua chung chong len nhau. */
public final class Timing {

    private final List<Double> values = new ArrayList<>();
    private final int factor;

    public Timing(int factor) { this.factor = Math.max(1, factor); }

    public Timing add(double v) {
        values.add(v);
        Collections.sort(values);
        return this;
    }

    Timing merge(Timing other) {
        Timing t = new Timing(factor);
        t.values.addAll(values);
        t.values.addAll(other.values);
        Collections.sort(t.values);
        return t;
    }

    public double low() { return values.get(0); }

    public double high() { return values.get((int) Math.ceil(values.size() / (double) factor) - 1); }

    public boolean overlaps(Timing o) { return low() <= o.high() && high() >= o.low(); }

    @Override
    public String toString() { return String.format("%.0f to %.0f ms", low(), high()); }
}
