package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.Level;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.LinkButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;

/** Cac muc bat tat cung loai, ve thanh mot hang nut thay vi moi muc mot dong. */
final class SettingChips extends Stack {

    /** Nut dang tat thi chu nhat, de nhin ra ngay cai nao dang bat. */
    private static final class Chip extends FlatButton {

        Chip(String text, Runnable action) { super(text, action); }

        @Override
        protected Color offInk() { return Palette.now().soft(); }
    }

    private final Level level;
    private final Map<Setting, Chip> chips = new LinkedHashMap<>();
    private final LinkButton reset;

    SettingChips(Level level, List<Setting> settings) {
        this.level = level;
        setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(7, 0, 8, 0)));
        ButtonRow row = new ButtonRow();
        for (Setting s : settings) {
            Chip c = new Chip(s.chip(), () -> flip(s));
            c.small();
            c.getAccessibleContext().setAccessibleName(s.label());
            c.setToolTipText(s.help() + "  (" + SettingRow.origin(s) + ")");
            chips.put(s, c);
            row.add(c);
        }
        reset = new LinkButton("", this::reset).small();
        row.add(reset);
        put(row, 0);
        refresh();
    }

    List<Setting> settings() { return List.copyOf(chips.keySet()); }

    private List<Setting> changed() { return chips.keySet().stream().filter(s -> level.isChanged(s.key())).toList(); }

    private void flip(Setting s) {
        level.set(s.key(), level.mixed(s.key()) || !(Boolean) level.value(s.key()));
        refresh();
    }

    private void reset() {
        changed().forEach(s -> level.reset(s.key()));
        refresh();
    }

    void refresh() {
        chips.forEach((s, c) -> {
            boolean mixed = level.mixed(s.key());
            c.on(!mixed && (Boolean) level.value(s.key()));
            c.text(mixed ? s.chip() + " (not the same)" : s.chip());
        });
        int n = changed().size();
        reset.text(level.base() ? "Reset" : n > 1 ? "Changed, use the defaults" : "Changed, use the default");
        if (reset.isVisible() == n > 0) return;
        reset.setVisible(n > 0);
        revalidate();
    }
}
