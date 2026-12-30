package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import java.awt.Color;
import java.awt.Dimension;
import java.util.Locale;

/** Nut bat tat mot muc do, kem so dong. Bat thi co mau cua muc do, tat thi mat mau. */
final class LevelButton extends FlatButton {

    private static final int SHORT = 10_000;

    private final LogLevel level;

    LevelButton(LogLevel level, Runnable toggle) {
        super(level.label, toggle);
        this.level = level;
        small();
        tone(LevelTone.of(level));
        count(0);
    }

    LogLevel level() { return level; }

    @Override
    protected Color offInk() { return Palette.now().soft(); }

    void count(int n) {
        text(level.label + " " + (n < SHORT ? n : n / 1000 + "k"));
        String tip = String.format("Show or hide the %s lines (%,d)", level.label.toLowerCase(Locale.ROOT), n);
        if (!tip.equals(getToolTipText())) setToolTipText(tip);
    }

    /** Luon chua cho cho chu dam, de cac nut ben canh khong xe dich khi bat tat. */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(getFontMetrics(Look.bold(0)).stringWidth(getText()) + getInsets().left + getInsets().right + 2, super.getPreferredSize().height);
    }
}
