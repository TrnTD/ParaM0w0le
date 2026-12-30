package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;

import java.util.Comparator;
import java.util.List;

/** Sap xep API theo mot cot. Bang nhau thi theo duong dan, nen dong khong nhay lung tung. */
final class ApiSort {

    static final Comparator<ApiEntry> PATH = Comparator.comparing((ApiEntry a) -> a.req().path()).thenComparing(a -> a.req().method()).thenComparing(ApiEntry::id);

    private ApiSort() { }

    /** Lan bam dau cua cot so la nhieu nhat truoc. */
    static Comparator<ApiEntry> by(Col c, boolean down, Found found) {
        Comparator<ApiEntry> first = switch (c) {
            case METHOD -> Comparator.comparing(a -> a.req().method());
            case SCANS -> Comparator.comparingInt(ApiSort::stage).thenComparing(a -> -a.progress());
            case FOUND -> Comparator.comparingInt((ApiEntry a) -> worst(found.list(a))).thenComparing(a -> -found.of(a));
            case SENT -> Comparator.comparingLong(a -> -a.requests());
            case STATUS -> Comparator.comparingInt(a -> a.resp().status());
            case LENGTH -> Comparator.comparingInt(a -> -length(a));
            default -> PATH;
        };
        return (down ? first.reversed() : first).thenComparing(PATH);
    }

    private static int worst(List<Finding> l) { return l.isEmpty() ? Integer.MAX_VALUE : l.get(0).severity().ordinal(); }

    /** Dang chay truoc, chua chon scan sau cung. */
    private static int stage(ApiEntry a) { return a.running() != null ? 0 : a.active() ? a.paused() ? 2 : 1 : a.jobs().isEmpty() ? 5 : a.finished() ? 4 : 3; }

    /** Do dai ca response, giong cot Length cua Burp. */
    static int length(ApiEntry a) { return a.resp().ok() ? a.resp().head().length() + 4 + a.resp().body().length() : 0; }
}
