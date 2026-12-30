package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.setup.Setup;
import com.trntd.param0w0le.ui.setup.SetupPanel;
import com.trntd.param0w0le.ui.log.LogPanel;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Nguoi dung da che ca thieu mau lan qua nhieu mau. Chi nut chinh, nut xoa, dung han, chay tiep va muc do log duoc co mau. */
class ButtonColourTest {

    private static final Set<String> COLOURED = Set.of("Add APIs", "New group", "Save", "Set up scans", "Group them", "Show", "Start", "Try again", "Delete", "Stop", "Resume", "Found", "Info", "Warning", "Error", "Debug");

    /** Nut co mau ma khong nam trong danh sach, va nut trong danh sach ma khong co mau. */
    private static void wrong(Container in, List<String> out) {
        for (Component c : in.getComponents()) {
            // nut noi "3 new" chi hien khi co dong moi nam ngoai tam mat
            if (c instanceof FlatButton b && b.getText().endsWith(" new")) continue;
            if (c instanceof FlatButton b && (b.tone() != Tone.PLAIN) != COLOURED.contains(b.getText().replaceAll(" [0-9]+k?$", ""))) out.add(b.getText());
            else if (c instanceof Container k) wrong(k, out);
        }
    }

    private static Tone tone(Container in, String text) { return Desk.find(in, FlatButton.class, b -> b.getText().startsWith(text) && !b.getText().startsWith("Stopped")).tone(); }

    @Test
    void onlyButtonsThatNeedAttentionHaveAColour() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ui(() -> {
                List<String> bad = new ArrayList<>();
                wrong(Desk.find(d.tab, TopBar.class, t -> true), bad);
                wrong(Desk.find(d.tab, LogPanel.class, t -> true), bad);
                wrong(Desk.find(d.tab, com.trntd.param0w0le.ui.apis.ApisView.class, t -> true), bad);
                assertEquals(List.of(), bad);
            });
        }
    }

    @Test
    void onlyResumeIsGreen() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            ApiEntry a = d.apis.get(0);
            ui(() -> {
                Container top = Desk.find(d.tab, TopBar.class, t -> true);
                d.state.refresh();
                assertEquals(Tone.GREEN, tone(top, "Resume all"));
                d.state.select(a);
                SetupPanel setup = new SetupPanel(d.state, new Setup(d.state, q -> true), c -> { }, () -> { });
                setup.refresh();
                assertEquals(Tone.PLAIN, tone(setup, "Pause"));
                assertEquals(Tone.RED, tone(setup, "Stop"));
                d.lab.engine.stop(a);
                setup.refresh();
                assertEquals(Tone.ROSE, tone(setup, "Try again"));
                assertEquals(Tone.ROSE, tone(top, "Add APIs"));
            });
        }
    }
}
