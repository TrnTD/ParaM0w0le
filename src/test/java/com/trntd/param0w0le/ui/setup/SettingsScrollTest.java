package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.settings.SettingsList;
import com.trntd.param0w0le.ui.settings.SettingsView;
import org.junit.jupiter.api.Test;

import javax.swing.JDialog;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.Arrays;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mo cai dat cua scan nao cung phai thay tu dau, con dang xem do thi khong bi keo di. */
class SettingsScrollTest {

    /** Thanh cuon keo di sau khi ve xong, nen moi buoc phai la mot luot rieng cua luong giao dien. */
    private static void still(Container in, int want, String when) throws Exception {
        for (int i = 0; i < 3; i++) ui(() -> { });
        ui(() -> {
            assertTrue(bar(in).getMaximum() - bar(in).getVisibleAmount() > 200, "there is something to scroll, " + when);
            assertEquals(want, bar(in).getValue(), when);
        });
    }

    private static JScrollBar bar(Container in) { return Desk.find(in, JScrollPane.class, s -> s.getViewport().getView() instanceof SettingsList).getVerticalScrollBar(); }

    private static void click(Hand h, Container in, ScanKind k, Runnable tick) throws Exception {
        ui(() -> {
            Component row = Desk.find(in, KindRow.class, r -> r.kind() == k);
            h.click(row, Hand.middle(row), 0, tick);
            tick.run();
        });
    }

    @Test
    void everyScanOpensAtTheTopInSetUpScans() throws Exception {
        try (Desk d = new Desk(false)) {
            SetupPanel[] made = new SetupPanel[1];
            Hand[] hand = new Hand[1];
            ui(() -> {
                d.state.select(d.apis.get(0));
                made[0] = new SetupPanel(d.state, new Setup(d.state, q -> true), b -> { }, d.state.ticked::clear);
                made[0].refresh();
                hand[0] = new Hand(made[0], 1180, 640);
            });
            SetupPanel p = made[0];
            still(p, 0, "just opened");
            click(hand[0], p, ScanKind.HEADER, p::refresh);
            still(p, 0, "after choosing Headers");
            ui(() -> bar(p).setValue(200));
            ui(p::refresh);
            still(p, 200, "a refresh leaves it alone");
            ui(() -> d.lab.settings.set(d.state.chosen(), ScanKind.HEADER, "names to add", "x-mine"));
            ui(p::refresh);
            still(p, 200, "changing a setting leaves it alone");
            click(hand[0], p, ScanKind.QUERY, p::refresh);
            still(p, 0, "after choosing Query params");
            ui(() -> bar(p).setValue(200));
            ui(() -> {
                d.state.select(d.apis.get(1));
                p.refresh();
            });
            still(p, 0, "after choosing another API");
            ui(hand[0]::close);
        }
    }

    /** Dong cua so roi mo lai cung API, cung scan thi cung phai ve dau. */
    @Test
    void openingTheWindowAgainStartsAtTheTop() throws Exception {
        try (Desk d = new Desk(false)) {
            Hand[] hand = new Hand[1];
            ui(() -> {
                SetupWindow.last = new Rectangle(-20_000, -20_000, 1180, 640);
                hand[0] = new Hand(d.tab, 1860, 980);
                Tick.of(d.tab);
            });
            for (int i = 0; i < 2; i++) {
                ui(() -> {
                    hand[0].settle();
                    Component b = Desk.button(d.tab, "Set up scans");
                    hand[0].click(b, Hand.middle(b), 0, () -> Tick.of(d.tab));
                });
                JDialog w = Arrays.stream(Window.getWindows()).filter(x -> x instanceof JDialog j && j.isVisible() && j.getTitle().equals("Set up scans")).map(JDialog.class::cast).findFirst().orElseThrow();
                still(w, 0, "opened, time " + (i + 1));
                ui(() -> bar(w).setValue(200));
                ui(() -> w.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke("ESCAPE")).actionPerformed(null));
            }
            ui(hand[0]::close);
        }
    }

    @Test
    void everyScanOpensAtTheTopInTheSettingsTab() throws Exception {
        try (Desk d = new Desk(false)) {
            SettingsView[] made = new SettingsView[1];
            Hand[] hand = new Hand[1];
            ui(() -> {
                made[0] = new SettingsView(d.state);
                hand[0] = new Hand(made[0], 1180, 640);
            });
            SettingsView v = made[0];
            still(v, 0, "just opened");
            ui(() -> bar(v).setValue(200));
            ui(v::refresh);
            still(v, 200, "a refresh leaves it alone");
            click(hand[0], v, ScanKind.HEADER, v::refresh);
            still(v, 0, "after choosing Headers");
            ui(hand[0]::close);
        }
    }
}
