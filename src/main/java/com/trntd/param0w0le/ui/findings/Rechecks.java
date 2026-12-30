package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Theo doi cac lan kiem tra lai de noi ket qua cho nguoi dung. Chi dung tren luong giao dien. */
public final class Rechecks {

    private static final int TICK_MS = 400;

    /** Scan do ten chi thu mot ten, scan khac thi mot lan chay tra loi cho moi ket qua cua no tren API do. */
    private record Run(ScanEngine engine, List<Finding> finds, ScanJob job) {

        boolean covers(ScanEngine e, Finding f) {
            Finding mine = finds.get(0);
            return engine == e && job.state() == JobState.WAITING && !f.kind().guesses() && f.kind() == mine.kind() && f.apiId() == mine.apiId();
        }
    }

    private static final List<Run> OPEN = new ArrayList<>();
    private static final Map<Finding, String> SAID = new WeakHashMap<>();
    private static Timer timer;

    private Rechecks() { }

    /** So ket qua se duoc kiem tra. Ket qua dang cho san thi khong them lan nua. */
    public static int start(ScanEngine engine, Collection<Finding> which) {
        int n = 0;
        for (Finding f : which) {
            if (OPEN.stream().anyMatch(r -> r.finds.contains(f))) continue;
            Run same = OPEN.stream().filter(r -> r.covers(engine, f)).findFirst().orElse(null);
            if (same != null) {
                same.finds.add(f);
            } else {
                ScanJob job = engine.recheck(f);
                if (job == null) continue;
                OPEN.add(new Run(engine, new ArrayList<>(List.of(f)), job));
            }
            n++;
        }
        update();
        return n;
    }

    /** Cau ngan cho nguoi dung, rong neu chua kiem tra lai lan nao. */
    public static String status(Finding f) { return SAID.getOrDefault(f, ""); }

    /** Cap nhat ca khi nguoi dung sang tab khac, va dung khi giao dien bi go. */
    public static void keepGoing(JComponent host) {
        update();
        if (OPEN.isEmpty() || timer != null || !host.isDisplayable()) return;
        timer = new Timer(TICK_MS, e -> {
            update();
            if (!OPEN.isEmpty() && host.isDisplayable()) return;
            ((Timer) e.getSource()).stop();
            timer = null;
        });
        timer.start();
    }

    private static void update() {
        for (Run r : List.copyOf(OPEN)) {
            ApiEntry api = r.engine.api(r.finds.get(0).apiId());
            boolean gone = api == null || r.job.cancelled();
            for (Finding f : r.finds) SAID.put(f, gone ? "The check was stopped." : r.job.state().over() ? result(r.job, f) : waiting(r, api));
            if (gone || r.job.state().over()) OPEN.remove(r);
        }
    }

    private static String waiting(Run r, ApiEntry api) {
        if (r.job.state() == JobState.RUNNING) return "Checking again...";
        return r.engine.paused() ? "Waiting to check again. The scan is paused."
                : api.paused() ? "Waiting to check again. This API is paused." : "Waiting to check again.";
    }

    private static String result(ScanJob job, Finding f) {
        if (job.state() != JobState.DONE) return "Couldn't check again: " + job.reason() + ".";
        return job.saw(f) ? "Checked again: still there." : "Checked again: didn't show up this time.";
    }
}
