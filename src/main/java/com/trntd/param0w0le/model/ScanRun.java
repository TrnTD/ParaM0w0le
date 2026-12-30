package com.trntd.param0w0le.model;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mot lan chay mot scan tren mot API, de nhat ky gom cac dong cua no lai. Dang chay thi doc so lieu tu ScanJob.
 * Chay xong thi chi giu vai con so, khong giu ScanJob, vi ScanJob co the om ca danh sach ten rat lon.
 */
public final class ScanRun {

    private record End(JobState state, String reason, long requests, int found, long millis) { }

    private static final AtomicInteger IDS = new AtomicInteger();

    private final int id = IDS.incrementAndGet();
    private final int apiId;
    private final String api;
    private final ScanKind kind;
    private final String check;
    private final long started = System.nanoTime();
    /** Ten cac thu tim thay, khong trung. */
    private final Set<String> names = new LinkedHashSet<>();
    private volatile ScanJob job;
    private volatile End end;

    public ScanRun(ApiEntry api, ScanJob job) {
        this.apiId = api.id();
        this.api = api.label();
        this.kind = job.kind();
        this.check = job.checkName();
        this.job = job;
    }

    public int id() { return id; }
    public int apiId() { return apiId; }
    public String api() { return api; }
    public ScanKind kind() { return kind; }
    /** Ten dang duoc kiem tra lai, rong neu day la scan binh thuong. */
    public String check() { return check; }

    /** Goi khi ScanJob da co trang thai cuoi. */
    public void end() {
        ScanJob j = job;
        if (j == null) return;
        end = new End(j.state(), j.reason(), j.requests(), j.found(), millis());
        job = null;
    }

    public boolean running() { return end == null; }

    private static End live(ScanJob j, long millis) { return new End(JobState.RUNNING, "", j.requests(), j.found(), millis); }

    private End now() {
        ScanJob j = job;
        // end duoc ghi truoc khi job bi bo, nen thay job rong thi chac chan da co end
        return j == null ? end : live(j, (System.nanoTime() - started) / 1_000_000);
    }

    public JobState state() { return now().state; }
    public String reason() { return now().reason; }
    public long requests() { return now().requests; }
    public int found() { return now().found; }
    public long millis() { return end != null ? end.millis : (System.nanoTime() - started) / 1_000_000; }

    /** Tu 0 den 1. */
    public double progress() {
        ScanJob j = job;
        return j == null ? 1 : j.progress();
    }

    public void found(String name) {
        synchronized (names) {
            names.add(name);
        }
    }

    public List<String> names() {
        synchronized (names) {
            return List.copyOf(names);
        }
    }
}
