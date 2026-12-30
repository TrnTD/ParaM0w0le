package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/**
 * Chuan bi scan cho tung API: tick, doi thu tu, chep sang API khac. Khong viec nao o day tu gui request,
 * chi start() va retry() moi chay. API dang chay thi scan vua tick xep hang chay tiep.
 */
public final class ScanPlan {

    private final ScanEngine engine;

    ScanPlan(ScanEngine engine) { this.engine = engine; }

    /** Tick mot scan. API da co scan nay thi giu nguyen. */
    public void tick(Collection<ApiEntry> to, ScanKind kind) {
        synchronized (engine) {
            for (ApiEntry a : to) if (a.job(kind) == null) a.put(a.active() ? new ScanJob(kind) : ScanJob.ready(kind));
            engine.nudge();
        }
    }

    /** Bo tick. Scan dang chay thi dung, nhung gi da tim thay van con. */
    public void untick(Collection<ApiEntry> from, ScanKind kind) { engine.unassign(from, kind); }

    /** Chay som hon (by = -1) hoac muon hon (by = 1). */
    public void move(ApiEntry a, ScanKind kind, int by) {
        synchronized (engine) {
            a.move(kind, by);
        }
    }

    /** Chay moi scan da tick ma chua chay cua cac API nay. API dang tam dung thi chay tiep luon. */
    public void start(Collection<ApiEntry> which) {
        synchronized (engine) {
            for (ApiEntry a : which) {
                List<ScanJob> ready = ready(a);
                if (ready.isEmpty()) continue;
                ready.forEach(j -> j.state(JobState.WAITING));
                if (a.holdReason().isEmpty()) a.paused(false);
                ApiBook.askFirst(a);
            }
            engine.nudge();
            engine.wake();
        }
    }

    /** Chay lai nhung scan bi loi hoac bi dung giua chung, giu nguyen thu tu. */
    public void retry(Collection<ApiEntry> which) {
        synchronized (engine) {
            for (ApiEntry a : which) broken(a).forEach(j -> a.put(engine.again(a, j.kind())));
            engine.nudge();
            engine.wake();
        }
    }

    /** Thay bo scan va cai dat rieng cua cac API nay bang cua from. Scan khong hop thi bo qua. */
    public void copy(ApiEntry from, Collection<ApiEntry> to, BiPredicate<ApiEntry, ScanKind> fits) {
        synchronized (engine) {
            Map<ScanKind, Map<String, Object>> own = from.own().all();
            for (ApiEntry a : to) {
                if (a == from) continue;
                a.kinds().forEach(k -> engine.unassign(List.of(a), k));
                a.paused(false);
                a.own().replace(own);
                for (ScanKind k : from.kinds()) if (fits.test(a, k)) a.put(ScanJob.ready(k));
            }
        }
    }

    public static List<ScanJob> ready(ApiEntry a) { return a.jobs().stream().filter(j -> j.state() == JobState.READY).toList(); }

    public static List<ScanJob> broken(ApiEntry a) {
        return a.jobs().stream().filter(j -> j.state() == JobState.FAILED || j.state() == JobState.STOPPED).toList();
    }

    /** API nay co gi de chep sang API khac khong. */
    public static boolean hasSetup(ApiEntry a) { return !a.jobs().isEmpty() || a.own().count() > 0; }
}
