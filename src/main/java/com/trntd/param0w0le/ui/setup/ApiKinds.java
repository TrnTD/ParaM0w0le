package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.apis.Found;
import com.trntd.param0w0le.ui.apis.ScanWords;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.TickBox.State;
import com.trntd.param0w0le.util.Text;

import java.util.List;
import java.util.Set;

/** Bo scan cua cac API dang duoc lam. */
final class ApiKinds implements KindModel {

    private static final Set<JobState> COMING = Set.of(JobState.READY, JobState.WAITING, JobState.RUNNING);

    private final UiState state;
    private final Setup act;

    ApiKinds(UiState state, Setup act) {
        this.state = state;
        this.act = act;
    }

    @Override
    public Face face(ScanKind k) {
        List<ApiEntry> on = state.chosen();
        return on.size() == 1 ? one(on.get(0), k) : many(on, k);
    }

    private Face one(ApiEntry a, ScanKind k) {
        ScanJob j = a.job(k);
        int own = a.own().count(k);
        String small = own == 0 ? "" : Text.plural(own, "own setting");
        if (j == null) {
            String why = state.whyNot(a, k);
            return new Face(State.OFF, "", why.isEmpty(), Span.soft(why), small, -1, 0);
        }
        List<ScanKind> coming = a.jobs().stream().filter(x -> COMING.contains(x.state())).map(ScanJob::kind).toList();
        List<ScanKind> movable = a.movable();
        String number = coming.contains(k) ? String.valueOf(coming.indexOf(k) + 1) : "";
        return new Face(State.ON, number, true, ScanWords.word(a, j, new Found(state.engine.findings().of(a.id())), state.engine.paused()), small, movable.indexOf(k), movable.size());
    }

    private Face many(List<ApiEntry> on, ScanKind k) {
        long have = on.stream().filter(a -> a.job(k) != null).count();
        long fit = on.stream().filter(a -> a.job(k) != null || state.whyNot(a, k).isEmpty()).count();
        String word = have > 0 ? "on " + have + " of " + on.size() : fit == 0 ? on.isEmpty() ? "" : state.whyNot(on.get(0), k) : fit < on.size() ? "fits " + fit + " of " + on.size() : "";
        return new Face(have == 0 ? State.OFF : have == fit ? State.ON : State.SOME, "", fit > 0, Span.soft(word), "", -1, 0);
    }

    @Override
    public void tick(ScanKind k) { act.tick(state.chosen(), k); }

    @Override
    public void move(ScanKind k, int by) { if (state.chosen().size() == 1) act.move(state.chosen().get(0), k, by); }

    @Override
    public String tip() { return state.chosen().size() > 1 ? "Tick to add a scan to every API you ticked. Click a name for its settings." : "Tick to run. Click a name for its settings."; }
}
