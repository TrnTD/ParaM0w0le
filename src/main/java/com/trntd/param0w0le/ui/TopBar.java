package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.add.AddDialog;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Pop;
import com.trntd.param0w0le.ui.kit.TabStrip;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.settings.SpeedPanel;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;

/** Thanh tren cung: ten, cac tab, toc do, tam dung, them API. */
final class TopBar extends JPanel implements Refreshable {

    private static final int SPEED_WIDTH = 440;

    private final UiState state;
    private final TabStrip tabs;
    private final FlatButton speed = new FlatButton("Speed", this::openSpeed);
    private final FlatButton pause = new FlatButton("Pause all", this::pause);
    private final Pop pop = new Pop();
    private SpeedPanel panel;

    TopBar(UiState state) {
        super(new BorderLayout());
        this.state = state;
        Palette p = Palette.now();
        setBackground(p.panel());
        setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(8, 14, 8, 14)));
        tabs = new TabStrip(i -> state.go(UiState.View.values()[i]), "APIs", "Findings", "Logger", "Settings");
        JLabel brand = Look.label("ParaM0w0le", Look.bold(2), p.ink());
        brand.setIcon(new Logo());
        brand.setIconTextGap(8);
        FlatButton add = new FlatButton("Add APIs", FlatButton.Style.PRIMARY, () -> new AddDialog(this, state).setVisible(true));
        add(middle(Look.row(16, brand, tabs)), BorderLayout.WEST);
        add(middle(Look.row(8, speed, pause, add)), BorderLayout.EAST);
        tabs.show(state.view().ordinal());
    }

    private static JPanel middle(JPanel row) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.add(row);
        return p;
    }

    void show(UiState.View v) { tabs.show(v.ordinal()); }

    private void openSpeed() {
        panel = new SpeedPanel(state);
        pop.toggle(speed, panel, SPEED_WIDTH);
    }

    private void pause() {
        ScanEngine e = state.engine;
        if (e.paused()) e.start(); else e.pause();
        e.log().info(e.paused() ? "Scan paused" : "Scan resumed");
        state.refresh();
    }

    @Override
    public void refresh() {
        ScanEngine e = state.engine;
        int max = state.settings.number("max requests per second");
        String now = e.paused() ? "paused" : e.running() ? e.requestsPerSecond() + (max > 0 ? " of " + max : "") + " req/s" : "idle";
        speed.text("Speed: " + now + (e.running() && !e.paused() ? max > 0 ? "" : ", no limit" : max > 0 ? ", max " + max + " req/s" : ", no limit"));
        pause.text(e.paused() ? "Resume all" : "Pause all");
        pause.tone(e.paused() ? Tone.GREEN : Tone.PLAIN);
        pause.setEnabled(e.paused() || e.running());
        long n = e.findings().all().stream().filter(f -> !f.falsePositive()).map(Finding::groupKey).distinct().count();
        long fresh = state.newFindings();
        tabs.name(1, n == 0 ? "Findings" : fresh == 0 ? "Findings " + n : "Findings " + n + " (" + fresh + " new)");
        if (pop.isOpen()) panel.refresh();
    }
}
