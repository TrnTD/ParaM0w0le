package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.TickBox.State;
import com.trntd.param0w0le.ui.setup.Face;
import com.trntd.param0w0le.ui.setup.KindModel;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bo scan duoc tick san cho moi API moi, theo thu tu chay. API dang co trong danh sach khong bi doi theo. */
final class UsualKinds implements KindModel {

    private final SettingsStore store;
    private final Runnable after;

    UsualKinds(SettingsStore store, Runnable after) {
        this.store = store;
        this.after = after;
    }

    @Override
    public Face face(ScanKind k) {
        List<ScanKind> usual = store.usualScans();
        int at = usual.indexOf(k);
        int n = store.ownCount(k);
        return new Face(at < 0 ? State.OFF : State.ON, at < 0 ? "" : String.valueOf(at + 1), true, Span.soft(n == 0 ? "" : Text.plural(n, "change")), "", at, at < 0 ? 0 : usual.size());
    }

    @Override
    public void tick(ScanKind k) {
        List<ScanKind> next = new ArrayList<>(store.usualScans());
        if (!next.remove(k)) next.add(k);
        save(next);
    }

    @Override
    public void move(ScanKind k, int by) {
        List<ScanKind> next = new ArrayList<>(store.usualScans());
        int at = next.indexOf(k);
        if (at < 0 || at + by < 0 || at + by >= next.size()) return;
        Collections.swap(next, at, at + by);
        save(next);
    }

    private void save(List<ScanKind> next) {
        store.usualScans(next);
        after.run();
    }

    @Override
    public String tip() { return "Ticked scans are added to every new API. Click a name for its default settings."; }
}
