package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Nho ten nao da duoc thu lai va ra sao, roi bao mot lan khi xong het. */
final class Retests {

    enum Result { WAITING, YES, NO, UNKNOWN }

    private record Key(ApiEntry api, ScanKind kind, String entry) { }

    private final UiState state;
    private final JComponent near;
    private final Map<Key, ScanJob> jobs = new HashMap<>();
    /** Nhung ten vua yeu cau ma chua bao ket qua. */
    private final List<Key> open = new ArrayList<>();
    // rieng voi nhip ve, vi phai bao ca khi dang mo tab khac
    private final Timer timer = new Timer(250, e -> settle());

    Retests(UiState state, JComponent near) {
        this.state = state;
        this.near = near;
    }

    void start(ApiEntry a, ScanKind k, List<String> entries) {
        for (String e : entries) {
            Key key = new Key(a, k, e);
            if (result(a, k, e) == Result.WAITING) continue;
            jobs.put(key, state.engine.retest(a, k, e));
            open.add(key);
        }
        timer.start();
    }

    Result result(ApiEntry a, ScanKind k, String entry) {
        ScanJob j = jobs.get(new Key(a, k, entry));
        if (j == null || j.cancelled()) return Result.UNKNOWN;
        if (!j.state().over()) return Result.WAITING;
        return j.state() != JobState.DONE ? Result.UNKNOWN : j.found() > 0 ? Result.YES : Result.NO;
    }

    boolean busy() { return !open.isEmpty(); }

    private void settle() {
        if (open.stream().anyMatch(k -> result(k.api, k.kind, k.entry) == Result.WAITING)) return;
        timer.stop();
        List<String> yes = names(Result.YES);
        List<String> no = names(Result.NO);
        open.clear();
        int n = yes.size() + no.size();
        Toast.show(near, n == 0 ? "Couldn't test it again, see the log"
                : n > 1 ? Text.plural(n, "name") + " tested again, " + (yes.isEmpty() ? "none" : String.valueOf(yes.size())) + " had an effect"
                : yes.isEmpty() ? no.get(0) + " has no effect this time" : yes.get(0) + " has an effect");
    }

    private List<String> names(Result r) {
        return open.stream().filter(k -> result(k.api, k.kind, k.entry) == r).map(k -> Marker.nameOf(k.entry)).toList();
    }
}
