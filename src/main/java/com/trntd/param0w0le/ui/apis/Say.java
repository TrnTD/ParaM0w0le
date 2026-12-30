package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.util.Text;

import java.util.List;
import java.util.stream.Collectors;

/** Mot cau noi API dang the nao va buoc tiep theo la gi. */
public final class Say {

    private Say() { }

    /** paused: ca extension dang tam dung. on khong rong. */
    public static String of(List<ApiEntry> on, boolean paused) { return on.size() == 1 ? one(on.get(0), paused) : many(on); }

    /** Trong tab APIs cac nut nay la hinh o cot Run, nen phai noi ro cho. Resume all o tren cung thi giu nguyen. */
    static String inTable(List<ApiEntry> on, boolean paused) { return of(on, paused).replaceAll("(ress (?:Start|Resume))(?! all)", "$1 in the Run column"); }

    private static String many(List<ApiEntry> on) {
        int ready = on.stream().mapToInt(a -> ScanPlan.ready(a).size()).sum();
        return "What you tick or change here applies to these " + on.size() + " APIs only."
                + (ready > 0 ? " " + Text.plural(ready, "scan") + " ready to start." : "");
    }

    private static String one(ApiEntry a, boolean paused) {
        if (ApiActions.held(a)) return a.holdReason().startsWith("DELETE") ? "DELETE can remove data, so this API waits. Press Resume to scan it anyway." : a.holdReason();
        String next = names(a, JobState.WAITING);
        long waiting = count(a, JobState.WAITING);
        ScanJob run = a.running();
        if (run != null) {
            String what = run.isCheck() ? "Checking " + run.checkName() + " again" : run.kind().label;
            if (a.paused() && !paused && !a.pauseReason().isEmpty()) return a.pauseReason() + " Press Resume to go on.";
            String now = !a.paused() && !paused ? what + (run.isCheck() ? "" : " is running") + late(run) : what + " is paused" + (paused ? " with everything else. Press Resume all at the top" : "");
            return now + (waiting > 0 ? ". " + next + (waiting > 1 ? " run next." : " runs next.") : ". Tick another scan to run it next.")
                    + (a.paused() && !paused ? " Press Resume to go on." : "");
        }
        if (waiting > 0) {
            if (paused) return "Everything is paused. Press Resume all at the top to run " + next + ".";
            if (a.paused()) return "Paused. Press Resume to run " + next + ".";
            return "Waiting for a free thread. " + next + " will run by " + (waiting > 1 ? "themselves." : "itself.");
        }
        String bad = a.jobs().stream().filter(j -> (j.state() == JobState.FAILED || j.state() == JobState.SKIPPED) && !j.reason().isEmpty())
                .map(j -> j.kind().label + (j.state() == JobState.FAILED ? " failed: " : " was skipped: ") + j.reason() + ".").collect(Collectors.joining(" "));
        String cut = a.jobs().stream().filter(j -> j.state() == JobState.STOPPED).map(j -> j.kind().label + " stopped before the end.").collect(Collectors.joining(" "));
        String past = (bad + " " + cut).strip();
        if (count(a, JobState.READY) > 0) return (past + " Press Start to run " + names(a, JobState.READY) + ".").strip();
        if (!past.isEmpty()) return past;
        return a.jobs().isEmpty() ? "Tick the scans this API should run. Nothing is sent until you press Start." : "Finished. Tick another scan to run it on this API.";
    }

    private static String late(ScanJob run) {
        int n = run.lateCount();
        return n == 0 ? "" : ". " + Text.plural(n, "name") + (n == 1 ? " is" : " are") + " tried again at the end, because a request with " + (n == 1 ? "it" : "them") + " got no answer";
    }

    private static long count(ApiEntry a, JobState s) { return a.jobs().stream().filter(j -> j.state() == s).count(); }

    private static String names(ApiEntry a, JobState s) {
        return a.jobs().stream().filter(j -> j.state() == s).map(j -> j.kind().label).collect(Collectors.joining(", then "));
    }
}
