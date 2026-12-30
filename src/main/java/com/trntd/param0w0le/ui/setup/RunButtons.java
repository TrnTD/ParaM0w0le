package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.apis.ApiActions;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Cac nut chay cua API dang chon. Chi hien nut bam duoc luc nay. Chi dung trong cua so Set up scans, tab APIs dung cot Run cua bang. */
public final class RunButtons {

    private final UiState state;
    public final FlatButton resume;
    public final FlatButton pause;
    public final FlatButton stop;
    public final FlatButton again;
    public final FlatButton start;

    public RunButtons(UiState state, Setup act) {
        this.state = state;
        resume = new FlatButton("Resume", () -> act.resume(state.chosen())).tone(Tone.GREEN);
        pause = new FlatButton("Pause", () -> act.pause(state.chosen()));
        stop = new FlatButton("Stop", () -> act.stop(state.chosen())).tone(Tone.RED);
        again = new FlatButton("Try again", FlatButton.Style.PRIMARY, () -> act.retry(state.chosen()));
        start = new FlatButton("Start", FlatButton.Style.PRIMARY, () -> act.start(state.chosen()));
        stop.setToolTipText("Stop the scan that is running. Scans that haven't run stay ticked");
        again.setToolTipText("Run the scans that failed or stopped again");
    }

    public void refresh() {
        List<ApiEntry> on = state.chosen();
        int ready = Setup.only(on, a -> !ScanPlan.ready(a).isEmpty()).size();
        int broken = Setup.only(on, a -> !a.active() && !ScanPlan.broken(a).isEmpty()).size();
        boolean held = on.stream().anyMatch(ApiActions::held);
        List<ApiEntry> live = Setup.only(on, Setup::live);
        boolean allPaused = !live.isEmpty() && live.stream().allMatch(ApiEntry::paused);
        resume.setVisible(held || allPaused);
        pause.setVisible(live.stream().anyMatch(a -> !a.paused()));
        stop.setVisible(!live.isEmpty() || held);
        again.setVisible(broken > 0 && ready == 0);
        again.text(on.size() == 1 ? "Try again" : "Try again on " + Text.plural(broken, "API"));
        boolean idle = ready == 0 && broken == 0 && !held && live.isEmpty();
        // chua co gi de chay thi van hien nut Start nhung mo di
        start.setVisible(ready > 0 || idle);
        start.setEnabled(ready > 0);
        start.text(on.size() < 2 ? on.size() == 1 && state.engine.groups().of(on.get(0)) != null ? "Start only this API" : "Start" : "Start on " + Text.plural(ready > 0 ? ready : on.size(), "API"));
    }
}
