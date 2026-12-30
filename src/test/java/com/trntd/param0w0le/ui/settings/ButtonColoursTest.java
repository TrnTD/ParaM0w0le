package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.ui.add.AddDialog;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.kit.MenuButton;
import org.junit.jupiter.api.Test;

import javax.swing.JMenuItem;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cac man hinh cai dat va scan: chi nut lam mat du lieu, dung han, va nut chinh moi co mau. */
class ButtonColoursTest {

    private static List<String> coloured(Container in) {
        List<String> out = new ArrayList<>();
        for (Component c : in.getComponents()) {
            if (c instanceof FlatButton b && b.tone() != Tone.PLAIN) out.add(b.getText());
            if (c instanceof Container k) out.addAll(coloured(k));
        }
        return out;
    }

    @Test
    void fewButtonsAreColoured() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            ui(() -> {
                d.lab.settings.set(ScanKind.HEADER, "confirmations", 9);
                assertEquals(List.of(), coloured(new SettingsView(d.state)));
                MenuButton more = Desk.find(new SettingsView(d.state), MenuButton.class, m -> true);
                JMenuItem reset = (JMenuItem) more.menu().getComponent(more.menu().getComponentCount() - 1);
                assertEquals("Reset all", reset.getText());
                assertTrue(reset.isEnabled());
                assertEquals(Tone.RED.strong(), reset.getForeground());
                assertEquals(List.of(), coloured(new SpeedPanel(d.state)));
                AddDialog add = new AddDialog(d.tab, d.state);
                assertEquals(List.of("Add and scan"), coloured(add.getContentPane()));
                add.dispose();
            });
        }
    }
}
