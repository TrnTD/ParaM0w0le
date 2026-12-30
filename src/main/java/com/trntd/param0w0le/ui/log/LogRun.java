package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ScanRun;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** Mot dong lon trong khung log: moi dong log cua mot lan scan, hoac mot su kien le (scan = null). */
final class LogRun {

    /** So cua dong log dau tien luc gom, khong doi ke ca khi dong do bi don di. */
    private final int key;
    private final ScanRun scan;
    private final List<LogEntry> lines = new ArrayList<>();
    private final int[] counts = new int[LogLevel.values().length];
    private final StringBuilder words = new StringBuilder();

    LogRun(LogEntry first) {
        key = first.id();
        scan = first.run();
        title(first.api());
        add(first);
    }

    private void title(String api) { word(api + " " + (scan == null ? "" : scan.kind().label)); }

    /** Chu de tim, viet thuong san vi moi lan go phim la tim lai het. */
    private void word(String s) { words.append(s.toLowerCase(Locale.ROOT)).append('\n'); }

    int key() { return key; }

    ScanRun scan() { return scan; }

    List<LogEntry> lines() { return Collections.unmodifiableList(lines); }

    LogEntry last() { return lines.get(lines.size() - 1); }

    int apiId() { return lines.get(0).apiId(); }

    String api() { return lines.get(0).api(); }

    boolean running() { return scan != null && scan.running(); }

    void add(LogEntry e) {
        int at = lines.size();
        while (at > 0 && lines.get(at - 1).id() > e.id()) at--;
        lines.add(at, e);
        counts[e.level().ordinal()]++;
        word(e.text());
    }

    /** Bo cac dong khong con trong nhat ky. */
    void keep(Predicate<LogEntry> ok) {
        if (lines.stream().allMatch(ok)) return;
        String api = api();
        List<LogEntry> left = lines.stream().filter(ok).toList();
        lines.clear();
        Arrays.fill(counts, 0);
        words.setLength(0);
        title(api);
        left.forEach(this::add);
    }

    int count(LogLevel l) { return counts[l.ordinal()]; }

    boolean has(Collection<LogLevel> any) { return any.stream().anyMatch(l -> count(l) > 0); }

    List<LogEntry> lines(Set<LogLevel> levels) {
        return levels.containsAll(EnumSet.allOf(LogLevel.class)) ? List.copyOf(lines) : lines.stream().filter(e -> levels.contains(e.level())).toList();
    }

    /** low da viet thuong. */
    boolean contains(String low) { return words.indexOf(low) >= 0; }
}
