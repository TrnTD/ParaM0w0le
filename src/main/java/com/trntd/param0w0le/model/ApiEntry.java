package com.trntd.param0w0le.model;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/** Mot API can scan, kem cac scan duoc chon rieng cho no. */
public final class ApiEntry {

    private final int id;
    private volatile Req req;
    private volatile Exchange base;
    private final Tag tag = new Tag();
    /** Dung theo thu tu chay, cung la thu tu nguoi dung tick. */
    private final List<ScanJob> jobs = new CopyOnWriteArrayList<>();
    private final OwnValues own = new OwnValues();
    /** Cac lan kiem tra lai, di truoc scan dang cho va khong dung toi scan nao. */
    private final Queue<ScanJob> checks = new ConcurrentLinkedQueue<>();
    private volatile boolean paused;
    private volatile String holdReason = "";
    /** Vi sao scan tu tam dung API nay, rong neu la nguoi dung bam. */
    private volatile String pauseReason = "";
    private volatile boolean busy;
    /** Nguoi dung da dong y scan API nay du no co the xoa du lieu, lan sau khong hoi nua. */
    private volatile boolean allowed;

    public ApiEntry(int id, Req req, Resp resp) { this(id, new Exchange(req, resp)); }

    public ApiEntry(int id, Exchange base) {
        this.id = id;
        this.req = base.req();
        this.base = base;
    }

    public int id() { return id; }
    public Req req() { return req; }
    /** Tra loi goc, Resp.none() neu chua co. */
    public Resp resp() { return base.resp(); }
    /** Request goc va tra loi, kem ban tin that cua Burp neu co. */
    public Exchange base() { return base; }
    public void base(Exchange e) { base = e; }
    /** Tra loi cho request goc. Nguoi dung vua sua request trong luc cho thi bo qua. */
    public synchronized void answered(Req to, Exchange e) { if (req == to) base = e; }
    /** Doi ca request goc. */
    public synchronized void edit(Exchange to) {
        req = to.req();
        base = to;
    }
    /** Mau va ghi chu cua nguoi dung. */
    public Tag tag() { return tag; }
    /** Gia tri cai dat rieng cua API nay. */
    public OwnValues own() { return own; }
    public String label() { return req.method() + " " + req.path(); }

    public boolean paused() { return paused; }
    public void paused(boolean v) {
        paused = v;
        pauseReason = "";
        if (!v) holdReason = "";
    }
    /** Scan tu tam dung, vi du khi server khong con tra loi. Bam Resume thi chay tiep. */
    public void pause(String why) {
        paused = true;
        pauseReason = why;
    }
    public String pauseReason() { return pauseReason; }
    /** Tam giu lai cho toi khi nguoi dung dong y. */
    public void hold(String why) {
        paused = true;
        holdReason = why;
    }
    public String holdReason() { return holdReason; }
    public boolean allowed() { return allowed; }
    public void allowed(boolean v) { allowed = v; }
    /** Dang co mot luong scan API nay. */
    public boolean busy() { return busy; }
    public void busy(boolean v) { busy = v; }

    public ScanJob job(ScanKind k) { return jobs.stream().filter(j -> j.kind() == k).findFirst().orElse(null); }

    /** Theo thu tu chay. */
    public List<ScanJob> jobs() { return jobs; }

    /** Scan da co thi thay ngay tai cho cua no, chua co thi them vao cuoi. */
    public synchronized void put(ScanJob job) {
        int i = kinds().indexOf(job.kind());
        if (i < 0) jobs.add(job); else jobs.set(i, job);
    }

    /** Dat scan nay chay sau cung. */
    public synchronized void putLast(ScanJob job) {
        remove(job.kind());
        jobs.add(job);
    }

    public synchronized ScanJob remove(ScanKind k) {
        ScanJob j = job(k);
        if (j != null) jobs.remove(j);
        return j;
    }

    public List<ScanKind> kinds() { return new ArrayList<>(jobs.stream().map(ScanJob::kind).toList()); }

    /** Xep lai theo thu tu nay, scan khong co trong do thi dung sau. */
    public synchronized void order(List<ScanKind> want) {
        List<ScanJob> next = new ArrayList<>(jobs);
        next.sort(Comparator.comparingInt(j -> want.contains(j.kind()) ? want.indexOf(j.kind()) : want.size()));
        if (next.equals(jobs)) return;
        jobs.clear();
        jobs.addAll(next);
    }

    /** Cac scan con doi duoc thu tu: da tick ma chua chay. */
    public List<ScanKind> movable() { return jobs.stream().filter(j -> j.state() == JobState.READY || j.state() == JobState.WAITING).map(ScanJob::kind).toList(); }

    /** Doi cho voi scan chua chay dung ngay truoc (by = -1) hoac ngay sau (by = 1). */
    public synchronized void move(ScanKind k, int by) {
        List<ScanKind> can = movable();
        int to = can.indexOf(k) + by;
        if (!can.contains(k) || to < 0 || to >= can.size()) return;
        List<ScanKind> next = kinds();
        java.util.Collections.swap(next, next.indexOf(k), next.indexOf(can.get(to)));
        order(next);
    }

    public void check(ScanJob job) { checks.add(job); }

    public void checked(ScanJob job) { checks.remove(job); }

    /** Moi viec cua API nay, viec kiem tra lai dung truoc. */
    public Stream<ScanJob> all() { return Stream.concat(checks.stream(), jobs.stream()); }

    public ScanJob running() {
        return all().filter(j -> j.state() == JobState.RUNNING).findFirst().orElse(null);
    }

    public ScanJob nextWaiting() {
        return all().filter(j -> j.state() == JobState.WAITING).findFirst().orElse(null);
    }

    /** Con viec dang chay hoac dang xep hang. */
    public boolean active() { return all().anyMatch(j -> j.state().busy()); }

    public boolean finished() { return jobs.stream().allMatch(j -> j.state().over()); }

    public int found() { return jobs.stream().mapToInt(ScanJob::found).sum(); }

    /** Tong request ma cac scan luc nay da gui. */
    public long requests() { return jobs.stream().mapToLong(ScanJob::requests).sum(); }

    public double progress() {
        return jobs.isEmpty() ? 0 : jobs.stream().mapToDouble(ScanJob::progress).average().orElse(0);
    }
}
