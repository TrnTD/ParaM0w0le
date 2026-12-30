package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.settings.catalog.GeneralSettings;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/** Bang chinh toc do mo tu nut Speed. */
public final class SpeedPanel extends Stack {

    /** So luong, request moi giay, thoi gian nghi. */
    private static final int[][] PRESETS = {{2, 10, 0}, {8, 50, 0}, {20, 0, 0}};
    private static final String[] KEYS = {"thread pool size", "max requests per second", "per-thread throttle"};

    private final UiState state;
    private final List<FlatButton> presets = List.of(new FlatButton("Gentle", () -> use(0)),
            new FlatButton("Normal", () -> use(1)), new FlatButton("Fast", () -> use(2)));
    private final List<SettingRow> rows = new ArrayList<>();
    private final WrapText now = new WrapText("");

    public SpeedPanel(UiState state) {
        this.state = state;
        setOpaque(true);
        setBackground(Palette.now().panel());
        setBorder(Look.pad(14, 16, 14, 16));
        put(Look.heading("Scan speed"), 0);
        put(Look.row(6, presets.toArray(Component[]::new)), 6);
        for (Setting s : GeneralSettings.SPEED.settings()) rows.add(put(new SettingRow(state.settings, null, s), 0));
        put(now, 10);
        refresh();
    }

    private void use(int i) {
        for (int k = 0; k < KEYS.length; k++) state.settings.set(null, KEYS[k], PRESETS[i][k]);
        refresh();
    }

    public void refresh() {
        SettingsStore s = state.settings;
        int match = -1;
        for (int i = 0; i < PRESETS.length; i++) {
            if (s.number(KEYS[0]) == PRESETS[i][0] && s.number(KEYS[1]) == PRESETS[i][1] && s.number(KEYS[2]) == PRESETS[i][2]) match = i;
        }
        for (int i = 0; i < presets.size(); i++) presets.get(i).on(i == match);
        rows.forEach(SettingRow::refresh);
        ScanEngine e = state.engine;
        now.text(e.paused() ? "The scan is paused." : !e.running() ? "Nothing is running."
                : "Now: " + Text.plural(e.activeThreads(), "thread") + ", " + e.requestsPerSecond() + " requests per second."
                + (e.slowed() ? " Slowed down because the server is overloaded." : ""));
        fit();
    }

    /** Bang noi co chieu cao co dinh tu luc mo, nen dong bao loi hien them thi phai noi cua so ra. */
    private void fit() {
        if (!(SwingUtilities.getWindowAncestor(this) instanceof JDialog d) || !d.isUndecorated() || getWidth() == 0) return;
        int more = heightFor(getWidth()) - getHeight();
        if (more != 0) d.setSize(d.getWidth(), d.getHeight() + more);
    }
}
