package com.trntd.param0w0le.log;

import com.trntd.param0w0le.model.ScanRun;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** Nhat ky trong bo nho, giu toi da MAX dong moi nhat. An toan khi nhieu luong cung ghi. */
public final class EventLog implements Journal<LogEntry> {

    public static final int MAX = 20_000;

    private final Shelf<LogEntry> shelf = new Shelf<>();
    private int lastId;
    private volatile Consumer<LogEntry> mirror = e -> { };

    /** Noi nhan them mot ban sao, vi du o Output cua Burp. */
    public void mirrorTo(Consumer<LogEntry> sink) { mirror = sink; }

    public void add(LogLevel level, int apiId, String api, String text, int findingId) { add(level, apiId, api, text, findingId, null); }

    /** Mot dong cua mot lan scan. */
    public void add(LogLevel level, ScanRun run, String text, int findingId) { add(level, run.apiId(), run.api(), text, findingId, run); }

    private void add(LogLevel level, int apiId, String api, String text, int findingId, ScanRun run) {
        LogEntry e;
        synchronized (this) {
            e = new LogEntry(++lastId, LocalTime.now(), level, apiId, api, text, findingId, run);
            shelf.add(e);
            trim();
        }
        mirror.accept(e);
    }

    private void trim() { while (shelf.size() > MAX) shelf.take(shelf.oldest()); }

    public void info(String text) { add(LogLevel.INFO, 0, "All APIs", text, 0); }
    public void warn(String text) { add(LogLevel.WARNING, 0, "All APIs", text, 0); }
    public void error(String text) { add(LogLevel.ERROR, 0, "All APIs", text, 0); }

    @Override
    public synchronized Changes<LogEntry> since(int id, int edit) { return shelf.since(id, edit); }

    public synchronized List<LogEntry> snapshot() { return shelf.all(); }

    /** Dong cuoi cung, null neu nhat ky trong. */
    public synchronized LogEntry newest() { return shelf.newest(); }

    public synchronized int size() { return shelf.size(); }

    /** Tra ve nhung dong thuc su bi xoa, de hoan tac bang restore(). */
    public synchronized List<LogEntry> remove(Collection<LogEntry> which) {
        List<LogEntry> gone = new ArrayList<>();
        for (LogEntry e : which) if (shelf.take(e)) gone.add(e);
        return gone;
    }

    public synchronized void restore(Collection<LogEntry> which) {
        which.forEach(shelf::putBack);
        trim();
    }

    public synchronized List<LogEntry> clear() {
        List<LogEntry> gone = shelf.all();
        shelf.clear();
        return gone;
    }
}
