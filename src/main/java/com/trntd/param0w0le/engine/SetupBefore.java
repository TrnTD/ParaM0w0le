package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nho bo scan va cai dat rieng cua vai API truoc khi sua, de Undo dua ve nhu cu.
 * Chi hoan tac phan chuan bi: scan da kip chay sau do thi giu nguyen, ket qua khong bao gio mat.
 */
public final class SetupBefore {

    private record Job(ScanJob job, JobState state) { }

    private record Was(Map<ScanKind, Job> jobs, List<ScanKind> order, Map<ScanKind, Map<String, Object>> own, boolean paused, String hold) { }

    private final Map<ApiEntry, Was> was = new LinkedHashMap<>();

    public static SetupBefore of(ScanEngine engine, Collection<ApiEntry> apis) {
        SetupBefore b = new SetupBefore();
        synchronized (engine) {
            for (ApiEntry a : apis) {
                Map<ScanKind, Job> jobs = new EnumMap<>(ScanKind.class);
                // doc trang thai ngay luc nay, vi scan bi huy se doi trang thai sau do
                for (ScanJob j : a.jobs()) jobs.put(j.kind(), new Job(j, j.state()));
                b.was.put(a, new Was(jobs, a.kinds(), a.own().all(), a.paused(), a.holdReason()));
            }
        }
        return b;
    }

    public void undo(ScanEngine engine) {
        // giu khoa cua engine de khong scan nao kip chay giua chung
        synchronized (engine) {
            boolean busy = false;
            for (Map.Entry<ApiEntry, Was> e : was.entrySet()) if (engine.apis().contains(e.getKey())) busy |= back(engine, e.getKey(), e.getValue());
            engine.settings().ownChanged();
            engine.nudge();
            if (busy) engine.wake();
        }
    }

    /** True neu co scan can chay tiep. */
    private static boolean back(ScanEngine engine, ApiEntry a, Was w) {
        boolean busy = false;
        for (ScanKind k : ScanKind.values()) {
            Job old = w.jobs.get(k);
            ScanJob now = a.job(k);
            if (now != null && (old != null && now == old.job || now.state() != JobState.READY && now.state() != JobState.WAITING)) continue;
            if (now != null) engine.unassign(List.of(a), k);
            if (old == null) continue;
            if (old.state.over()) a.put(old.job);
            else if (old.state == JobState.READY) a.put(ScanJob.ready(k));
            else {
                a.put(new ScanJob(k));
                busy = true;
            }
        }
        a.order(w.order);
        a.own().replace(w.own);
        if (busy && !w.hold.isEmpty()) a.hold(w.hold); else if (busy && w.paused) a.paused(true);
        return busy;
    }
}
