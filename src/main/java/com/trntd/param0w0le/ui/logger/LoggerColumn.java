package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.ui.kit.FlatTable.Cell;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Shown;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.function.Function;

/** Cac cot cua Logger: ten, do rong, chu hien ra va cach sap xep. */
enum LoggerColumn {
    ID("#", 60, r -> Cell.soft(String.valueOf(r.id())), Comparator.comparing(LoggedRequest::id)),
    TIME("Time", 78, LoggerColumn::time, Comparator.comparing(LoggedRequest::id)),
    API("API", 200, r -> Cell.of(cut(Shown.text(r.api()))), Comparator.comparing(LoggedRequest::api)),
    SCAN("Scan", 140, r -> Cell.of(r.kind().label), Comparator.comparing(r -> r.kind().label)),
    METHOD("Method", 74, r -> Cell.of(r.method()), Comparator.comparing(r -> r.method())),
    HOST("Host", 160, r -> Cell.of(Shown.text(r.host())), Comparator.comparing(LoggedRequest::host)),
    URL("Path", 520, r -> Cell.of(cut(Shown.text(r.target()))), Comparator.comparing(r -> r.target())),
    STATUS("Status", 90, LoggerColumn::status, Comparator.comparing(r -> r.status())),
    LENGTH("Length", 76, r -> Cell.of(r.status() != 0 ? String.valueOf(r.length()) : ""), Comparator.comparing(LoggedRequest::length)),
    TYPE("Type", 120, r -> Cell.soft(r.type()), Comparator.comparing(r -> r.type())),
    TOOK("Took", 76, r -> Cell.of(r.status() != 0 ? Math.round(r.millis()) + " ms" : ""), Comparator.comparing(r -> r.millis())),
    NOTE("Note", 220, r -> Cell.of(r.tag().note().replaceAll("\\s+", " ")), Comparator.comparing(r -> r.tag().note(), String.CASE_INSENSITIVE_ORDER));

    static final DateTimeFormatter TIMES = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MAX = 400;

    final String label;
    final int width;
    final Function<LoggedRequest, Cell> cell;
    final Comparator<LoggedRequest> order;

    LoggerColumn(String label, int width, Function<LoggedRequest, Cell> cell, Comparator<LoggedRequest> order) {
        this.label = label;
        this.width = width;
        this.cell = cell;
        this.order = order;
    }

    /** Cot co the dai thi duoc gian ra theo cua so. */
    boolean stretches() { return this == API || this == HOST || this == URL || this == NOTE; }

    private static Cell time(LoggedRequest r) { return Cell.soft(TIMES.format(r.time())); }

    private static String cut(String s) { return s.length() > MAX ? s.substring(0, MAX) + "…" : s; }

    private static Cell status(LoggedRequest r) {
        Palette p = Palette.now();
        int s = r.status();
        return switch (s / 100) {
            case 0 -> new Cell("No answer", p.bad(), null);
            case 4 -> new Cell(String.valueOf(s), p.warn(), Look.bold(0));
            case 5 -> new Cell(String.valueOf(s), p.bad(), Look.bold(0));
            default -> Cell.of(String.valueOf(s));
        };
    }
}
