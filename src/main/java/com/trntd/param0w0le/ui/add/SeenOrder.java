package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.ui.BurpActions.Seen;

import java.util.Comparator;

/** Cach sap xep danh sach lay tu site map. */
enum SeenOrder {
    SITE_MAP("Site map order", null),
    PATH("By path", Comparator.comparing(Seen::path).thenComparing(Seen::origin).thenComparing(Seen::method)),
    METHOD("By method", Comparator.comparing(Seen::method).thenComparing(Seen::origin).thenComparing(Seen::path)),
    HOST("By host", Comparator.comparing(Seen::origin).thenComparing(Seen::path).thenComparing(Seen::method));

    final String label;
    /** Null la giu nguyen thu tu Burp dua. */
    final Comparator<Seen> by;

    SeenOrder(String label, Comparator<Seen> by) {
        this.label = label;
        this.by = by;
    }
}
