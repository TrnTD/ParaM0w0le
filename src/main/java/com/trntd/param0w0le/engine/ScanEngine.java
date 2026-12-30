package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Transport;
import com.trntd.param0w0le.scan.Environment;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Danh sach API, scan cua tung API va nhung gi tim thay. Moi thay doi trang thai deu goi dispatch()
 * de Workers xem co viec nao chay duoc.
 */
public final class ScanEngine {

    private final SettingsStore settings;
    private final EventLog log;
    private final RequestLog requests;
    private final RateLimiter limiter;
    private final Gate gate = new Gate();
    private final Memory memory = new Memory();
    private final FindingStore findings = new FindingStore();
    private final List<Consumer<Finding>> onFinding = new CopyOnWriteArrayList<>();
    private final ApiBook book;
    private final GroupBook groupBook = new GroupBook(this::api);
    private final Groups groups = new Groups(this, groupBook);
    private final ScanPlan plan = new ScanPlan(this);
    private final Workers workers;

    public ScanEngine(SettingsStore settings, Transport transport, Environment environment, EventLog log) {
        this.settings = settings;
        this.log = log;
        this.requests = new RequestLog(settings);
        this.book = new ApiBook(settings, findings);
        this.limiter = new RateLimiter(() -> settings.number("max requests per second"), () -> settings.on("back off"));
        JobRunner runner = new JobRunner(settings, transport, environment, log, requests, limiter, gate, memory, findings,
                f -> onFinding.forEach(l -> l.accept(f)));
        this.workers = new Workers(this, runner, groupBook, gate);
        settings.onAnyChange(this::dispatch);
    }

    public List<ApiEntry> apis() { return book.all(); }
    public ApiEntry api(int id) { return book.all().stream().filter(a -> a.id() == id).findFirst().orElse(null); }
    SettingsStore settings() { return settings; }
    public FindingStore findings() { return findings; }
    /** Chuan bi scan cho tung API: tick, doi thu tu, chep sang API khac, Start. */
    public ScanPlan plan() { return plan; }
    /** Xep API thanh nhom va chay ca nhom. */
    public Groups groups() { return groups; }
    public Memory memory() { return memory; }
    public EventLog log() { return log; }
    /** Moi request cac scan da gui. */
    public RequestLog requests() { return requests; }
    public void onFinding(Consumer<Finding> l) { onFinding.add(l); }

    public synchronized boolean running() { return workers.running(); }
    public synchronized int activeThreads() { return workers.active(); }
    public int requestsPerSecond() { return limiter.perSecond(); }
    public boolean slowed() { return limiter.slowed(); }

    /** Them API vao danh sach voi cac scan nay da xep hang, chua chay cho toi khi goi start() hay wake(). */
    public AddResult add(List<Exchange> requests, Collection<ScanKind> kinds) { return add(requests, kinds, true); }

    /** run = false: chi tick san cac scan, khong gui gi cho toi khi nguoi dung bam Start o API do. */
    public synchronized AddResult add(List<Exchange> requests, Collection<ScanKind> kinds, boolean run) {
        AddResult r = book.add(requests, kinds, run);
        dispatch();
        return r;
    }

    /**
     * Doi request goc cua API. Scan nao cung ve chua bat dau vi chung chay tren request cu, ket qua thi giu.
     * False neu request nay da co trong danh sach.
     */
    public synchronized boolean edit(ApiEntry api, Exchange to) {
        ApiEntry same = book.similar(to);
        if (same != null && same != api) return false;
        cancel(api);
        book.edit(api, to);
        api.kinds().forEach(k -> api.put(ScanJob.ready(k)));
        api.paused(false);
        ApiGroup g = groupBook.of(api);
        if (g != null && g.going()) plan.start(List.of(api)); else nudge();
        return true;
    }

    /** API trong danh sach bi coi la giong request nay, null neu chua co. */
    public synchronized ApiEntry similar(Exchange e) { return book.similar(e); }

    /** Bat dau hoac chay tiep. */
    public synchronized void start() { workers.start(); }

    /** Chay viec moi them, tru khi nguoi dung dang tam dung. */
    public synchronized void wake() { workers.wake(); }

    public synchronized void pause() { workers.pause(); }

    public synchronized boolean paused() { return workers.paused(); }

    /** Neu dang chay thi xem con viec nao lam tiep duoc, dang nghi thi thoi. */
    synchronized void nudge() {
        gate.wake();
        dispatch();
    }

    /** Dung rieng mot API. Scan dang cho thi ve lai trang thai chua bat dau. */
    public synchronized void stop(ApiEntry api) {
        cancel(api);
        api.paused(false);
        gate.wake();
        dispatch();
    }

    private static void cancel(ApiEntry a) {
        for (ScanJob j : a.all().toList()) {
            boolean waiting = j.state() == JobState.WAITING;
            cancel(j);
            if (waiting && j.isCheck()) a.checked(j);
        }
    }

    private static void cancel(ScanJob j) {
        if (!j.state().busy()) return;
        if (j.state() == JobState.WAITING && !j.isCheck()) {
            j.state(JobState.READY);
            return;
        }
        boolean waiting = j.state() == JobState.WAITING;
        j.cancel();
        if (waiting) j.finish(JobState.STOPPED, "Stopped");
    }

    public synchronized void pause(ApiEntry api, boolean paused) {
        if (!paused && !api.holdReason().isEmpty()) api.allowed(true);
        api.paused(paused);
        gate.wake();
        if (paused) dispatch(); else wake();
    }

    /** Bat mot scan cho API va chay luon. Dang co san thi giu nguyen. */
    public synchronized void assign(Collection<ApiEntry> to, ScanKind kind) {
        for (ApiEntry a : to) {
            if (a.job(kind) != null) continue;
            a.put(new ScanJob(kind));
            ApiBook.askFirst(a);
        }
        wake();
    }

    /** Bo mot scan khoi API. Nhung gi da tim thay van con. */
    public synchronized void unassign(Collection<ApiEntry> from, ScanKind kind) {
        for (ApiEntry a : from) {
            ScanJob j = a.remove(kind);
            if (j != null) j.cancel();
        }
        gate.wake();
        dispatch();
    }

    /** Chay lai tu dau moi scan cua cac API nay. */
    public synchronized void restart(Collection<ApiEntry> which) {
        for (ApiEntry a : which) for (ScanJob j : List.copyOf(a.jobs())) if (j.state().over()) restart(a, j.kind());
    }

    /** Chay lai mot scan, xep sau nhung scan dang cho. */
    public synchronized void restart(ApiEntry a, ScanKind kind) {
        a.putLast(again(a, kind));
        gate.wake();
        wake();
    }

    /** Ban chay moi cua scan nay, ban cu bi huy. Ben goi tu dat no vao cho. */
    ScanJob again(ApiEntry a, ScanKind kind) {
        ScanJob old = a.job(kind);
        if (old != null) old.cancel();
        if (kind.unit == ScanKind.Unit.TARGET) memory.releaseTargets(kind.id + "|");
        ApiBook.askFirst(a);
        return new ScanJob(kind);
    }

    /**
     * Kiem tra lai mot ket qua: scan do ten thi chi thu dung ten do, scan khac thi chay lai ca scan.
     * Chay rieng nen khong huy va khong xoa so lieu cua scan chinh. Null neu API khong con.
     */
    public synchronized ScanJob recheck(Finding f) {
        ApiEntry a = api(f.apiId());
        return a == null ? null : retest(a, f.kind(), f.names().stream().map(n -> entry(a.job(f.kind()), n)).collect(Collectors.joining(Finding.BETWEEN)));
    }

    /** Ten trong danh sach co the kem gia tri rieng, vi du debug~true, thi phai thu dung gia tri do. */
    private static String entry(ScanJob list, String name) {
        if (list == null) return name;
        return list.names().stream().filter(n -> Marker.nameOf(n).equals(name)).findFirst().orElse(name);
    }

    /** Thu rieng mot ten. */
    public synchronized ScanJob retest(ApiEntry a, ScanKind kind, String name) {
        ScanJob j = ScanJob.check(kind, name);
        a.check(j);
        wake();
        return j;
    }

    /** Dung mot kieu scan tren cac API nay, scan khac van chay. */
    public synchronized void stop(Collection<ApiEntry> on, ScanKind kind) {
        for (ApiEntry a : on) if (a.job(kind) != null) cancel(a.job(kind));
        gate.wake();
        dispatch();
    }

    /** Xoa API va ket qua cua no. Giu gia tri tra ve de hoan tac bang restore(). */
    public synchronized Removed remove(Collection<ApiEntry> which) {
        Removed r = book.remove(which);
        gate.wake();
        dispatch();
        return r;
    }

    /** Dua API vua xoa tro lai. Scan nao dang do thi xep hang chay lai tu dau. */
    public synchronized void restore(Removed r) {
        book.restore(r);
        wake();
    }

    /** Nap lai nhung gi da luu, khong tu chay. Goi mot lan luc khoi dong. */
    public synchronized void load(List<ApiEntry> saved, Map<Integer, String> sameKeys, List<Finding> finds) { book.load(saved, sameKeys, finds); }

    /** Khoa dung de nhan ra API trung nhau. */
    public synchronized String sameKey(ApiEntry a) { return book.key(a); }

    public void close() { workers.close(); }

    private void dispatch() { workers.dispatch(); }
}
