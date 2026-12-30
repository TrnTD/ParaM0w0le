package com.trntd.param0w0le.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Mot scan tren mot API, kem tien do. Luong scan ghi, luong giao dien doc. */
public final class ScanJob {

    /** Do brute force thi ten sinh ra mai, khong giu het. */
    private static final int MAX_NAMES = 200_000;

    private final ScanKind kind;
    private volatile JobState state = JobState.WAITING;
    private volatile String reason = "";
    private volatile long total;
    private final AtomicLong tested = new AtomicLong();
    private final AtomicLong requests = new AtomicLong();
    private final AtomicInteger found = new AtomicInteger();
    private volatile boolean cancelled;
    private final List<String> names = new ArrayList<>();
    /** Ten khong co tra loi, se thu lai sau cung. */
    private final Set<String> late = ConcurrentHashMap.newKeySet();

    /** Ten can kiem tra lai, rong neu day la scan binh thuong. */
    private final String check;
    /** Nhung ket qua da thay trong lan chay nay, ke ca cai da co san. */
    private final Set<String> seen = ConcurrentHashMap.newKeySet();

    public ScanJob(ScanKind kind) { this(kind, ""); }

    private ScanJob(ScanKind kind, String check) {
        this.kind = kind;
        this.check = check;
    }

    /** Scan vua tick, nam yen cho toi khi nguoi dung bam Start. */
    public static ScanJob ready(ScanKind kind) {
        ScanJob j = new ScanJob(kind);
        j.state = JobState.READY;
        return j;
    }

    /** Thu lai mot ten da tim thay. Scan khong do ten thi chay lai ca scan do. */
    public static ScanJob check(ScanKind kind, String name) { return new ScanJob(kind, name); }

    /** Mot scan da xong tu lan mo Burp truoc. Danh sach ten khong duoc luu. */
    public static ScanJob saved(ScanKind kind, JobState state, String reason, long total, long tested, long requests, int found) {
        ScanJob j = new ScanJob(kind);
        j.total = total;
        j.tested.set(tested);
        j.requests.set(requests);
        j.found.set(found);
        j.finish(state, reason);
        return j;
    }

    public boolean isCheck() { return !check.isEmpty(); }
    /** Ten duy nhat can thu, rong nghia la thu ca danh sach. */
    public String onlyName() { return kind.guesses() ? check : ""; }
    /** Ten dang duoc kiem tra lai. */
    public String checkName() { return check; }
    /** Lan chay nay co thay lai ket qua do khong. */
    public boolean saw(Finding f) { return seen.contains(f.groupKey()); }

    public ScanKind kind() { return kind; }
    public JobState state() { return state; }
    /** Vi sao bi bo qua hoac hong, de hien cho nguoi dung. */
    public String reason() { return reason; }
    public long total() { return total; }
    public long tested() { return tested.get(); }
    public long requests() { return requests.get(); }
    public int found() { return found.get(); }
    public boolean cancelled() { return cancelled; }

    public void state(JobState s) { state = s; }
    public void finish(JobState s, String why) { reason = why; state = s; }
    public void total(long n) { total = n; }
    public void addTotal(long n) { total += n; }

    /** Ghi them ten se thu, theo dung thu tu gui. Ten thu i da gui xong khi i < tested(). */
    public void addNames(List<String> more) {
        synchronized (names) {
            if (names.size() < MAX_NAMES) names.addAll(more);
        }
        total += more.size();
    }

    public List<String> names() {
        synchronized (names) {
            return List.copyOf(names);
        }
    }

    public int nameCount() {
        synchronized (names) {
            return names.size();
        }
    }

    public void late(List<String> more) { late.addAll(more); }
    public void settled(List<String> done) { done.forEach(late::remove); }
    public boolean isLate(String name) { return late.contains(name); }
    /** Con bao nhieu ten doi thu lai vi khong co tra loi. */
    public int lateCount() { return late.size(); }

    public void addTested(long n) { tested.addAndGet(n); }
    public void addRequest() { requests.incrementAndGet(); }
    public void addFound(Finding f) {
        found.incrementAndGet();
        seen.add(f.groupKey());
    }
    public void cancel() { cancelled = true; }

    /** Tu 0 den 1. */
    public double progress() {
        if (state == JobState.DONE || state == JobState.SKIPPED) return 1;
        return total <= 0 ? 0 : Math.min(0.999, tested.get() / (double) total);
    }
}
