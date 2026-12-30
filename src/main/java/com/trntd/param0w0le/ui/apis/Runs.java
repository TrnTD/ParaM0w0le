package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.setup.Setup;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Hai nut trong cot Run cua mot API. Dong da tick thi ap dung cho moi API da tick. */
final class Runs {

    private static final String LATER = ". Everything is paused, so it waits until you press Resume all";

    private final UiState state;
    private final Setup setup;

    Runs(UiState state, Setup setup) {
        this.state = state;
        this.setup = setup;
    }

    private List<ApiEntry> on(ApiEntry a) { return state.ticked.has(a) ? state.chosen() : List.of(a); }

    /** Cac API ma nut cua dong nay se thuc su tac dung. */
    private List<ApiEntry> fits(ApiEntry a) {
        Go go = Go.of(a);
        return on(a).stream().filter(b -> go.with(Go.of(b))).toList();
    }

    void go(ApiEntry a) {
        List<ApiEntry> on = fits(a);
        switch (Go.of(a)) {
            case START, RETRY -> setup.finish(on);
            case PAUSE -> setup.pause(on);
            case RESUME -> setup.resume(on);
            case AGAIN -> setup.again(on);
            case NONE -> { }
        }
    }

    boolean canStop(ApiEntry a) { return on(a).stream().anyMatch(ApiEntry::active); }

    void stop(ApiEntry a) { setup.stop(on(a)); }

    String tip(ApiEntry a) {
        Go go = Go.of(a);
        int n = fits(a).size();
        String text = switch (go) {
            case NONE -> "No scans chosen yet. Click to choose them";
            case AGAIN -> n > 1 ? "Run every scan of the " + n + " ticked APIs again" : "Run every scan again";
            case RETRY -> n > 1 ? many("Run what isn't finished on", n) : "Try again: run the scans that failed, stopped or haven't run";
            case START -> n > 1 ? many("Start", n) : state.engine.groups().of(a) == null ? "Start" : "Start only this API";
            default -> n > 1 ? many(go.label, n) : go.label;
        };
        return text + (state.engine.paused() && go != Go.PAUSE && go != Go.NONE ? LATER : "");
    }

    private static String many(String verb, int n) { return verb + " the " + n + " ticked APIs"; }

    String stopTip(ApiEntry a) {
        long n = on(a).stream().filter(ApiEntry::active).count();
        return n == 0 ? "Nothing to stop" : "Stop" + (n > 1 ? " the " + Text.plural(n, "ticked API") : "") + ". Scans that haven't run stay chosen";
    }

    boolean canStop(ApiGroup g) { return state.engine.groups().members(g).stream().anyMatch(ApiEntry::active); }

    String tip(ApiGroup g) {
        Go go = GroupState.of(state.engine, g).go();
        String text = switch (go) {
            case NONE -> "No scans chosen yet. Click to choose them";
            case AGAIN -> "Run every scan in this group again";
            default -> go.label + " this group";
        };
        return text + (state.engine.paused() && go != Go.PAUSE && go != Go.NONE ? LATER : "");
    }

    String stopTip(ApiGroup g) { return canStop(g) ? "Stop this group. Scans that haven't run stay chosen" : "Nothing to stop"; }
}
