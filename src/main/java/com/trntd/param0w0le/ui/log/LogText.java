package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** Dong log duoi dang chu, dung khi chep va khi luu ra file. */
final class LogText {

    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private LogText() { }

    static String of(List<LogEntry> lines) { return lines.stream().map(LogText::of).collect(Collectors.joining("\n")); }

    private static String of(LogEntry e) {
        return TIME.format(e.time()) + "\t" + e.level().label + "\t" + flat(e.api()) + "\t" + flat(e.text());
    }

    /** Moi dong log phai nam tren dung mot dong. */
    private static String flat(String s) { return s.replaceAll("[\\t\\r\\n]+", " "); }
}
