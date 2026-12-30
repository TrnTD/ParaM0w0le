package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Mot nhom dang the nao, va nut chinh cua no phai lam gi. */
record GroupState(Go go, List<Span> say) {

    static GroupState of(ScanEngine engine, ApiGroup g) { return of(g, engine.groups().members(g), engine.paused()); }

    /** all: cac API cua nhom theo thu tu. paused: ca extension dang tam dung. */
    static GroupState of(ApiGroup g, List<ApiEntry> all, boolean paused) {
        int none = (int) all.stream().filter(a -> a.jobs().isEmpty()).count();
        if (none == all.size()) return new GroupState(Go.NONE, List.of(plain("Not started"), Span.soft(", no scans chosen")));
        List<Span> say = new ArrayList<>();
        Go go = go(g, all, paused, say);
        return new GroupState(go, say);
    }

    private static Go go(ApiGroup g, List<ApiEntry> all, boolean paused, List<Span> say) {
        List<ApiEntry> live = all.stream().filter(GroupState::busy).toList();
        ApiEntry now = live.stream().filter(a -> a.id() == g.turn()).findFirst().orElse(live.isEmpty() ? null : live.get(0));
        boolean one = g.mode() == ApiGroup.Mode.ONE;
        String at = now == null ? "" : one ? " " + (all.indexOf(now) + 1) + " of " + all.size() : " " + live.size() + " at once";
        if (now != null) {
            boolean held = one ? ApiActions.held(now) : live.stream().allMatch(ApiActions::held);
            boolean stuck = one ? now.paused() : live.stream().allMatch(ApiEntry::paused);
            if (held) say.add(plain("Waiting for you at" + (one ? at : " " + Text.plural(live.size(), "API"))));
            else if (stuck) say.add(plain("Paused" + (one ? " at" + at : "")));
            else if (paused) say.add(plain("Paused with everything else"));
            else say.add(Span.of("Running" + at, Tone.BLUE, true));
            without(all, say);
            return stuck ? Go.RESUME : Go.PAUSE;
        }
        ApiEntry bad = first(all, a -> !ScanPlan.broken(a).isEmpty());
        ApiEntry next = first(all, a -> !ScanPlan.ready(a).isEmpty());
        if (bad != null) {
            boolean failed = bad.jobs().stream().anyMatch(j -> j.state() == JobState.FAILED);
            String text = (failed ? "Failed at " : "Stopped at ") + (all.indexOf(bad) + 1) + " of " + all.size();
            say.add(failed ? Span.of(text, Tone.RED, true) : plain(text));
            without(all, say);
            return Go.RESUME;
        }
        // con API chua chay thi khong duoc noi la xong
        int idle = idle(all);
        say.add(idle == 0 ? Span.of("Finished", Tone.GREEN, false) : plain(idle == all.size() ? "Not started" : idle + " of " + all.size() + " not started"));
        return next != null ? Go.START : Go.AGAIN;
    }

    private static int idle(List<ApiEntry> all) { return (int) all.stream().filter(a -> Tally.stage(a, false) == Tally.Part.IDLE).count(); }

    /** Chi noi API chua chon scan. Scan chua chay thi dong duoi da dem, noi o day nua se ra hai so khac nhau. */
    private static void without(List<ApiEntry> all, List<Span> say) {
        long none = all.stream().filter(a -> a.jobs().isEmpty()).count();
        if (none > 0) say.add(Span.soft(", " + none + " without scans"));
    }

    private static Span plain(String text) { return new Span(text, com.trntd.param0w0le.ui.kit.Palette.now().ink(), true); }

    private static ApiEntry first(List<ApiEntry> all, Predicate<ApiEntry> which) { return all.stream().filter(which).findFirst().orElse(null); }

    private static boolean busy(ApiEntry a) { return a.jobs().stream().anyMatch(j -> j.state().busy()); }
}
