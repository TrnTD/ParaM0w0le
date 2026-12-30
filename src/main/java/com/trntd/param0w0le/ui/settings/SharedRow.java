package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.ui.kit.Clicks;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.event.ActionEvent;

/** Dong dau cot trai cua tab Settings: nhung gia tri dung chung cho moi scan. */
final class SharedRow extends Stack {

    private boolean on;
    private boolean drawn;

    SharedRow(Runnable open) {
        setOpaque(true);
        WrapText title = put(new WrapText("Shared by every scan", Look.bold(0), Palette.now().ink()), 0);
        WrapText say = put(new WrapText("Speed, wordlists and everything else, unless a scan or an API has its own value"), 0);
        getAccessibleContext().setAccessibleName("Shared by every scan");
        setFocusable(true);
        for (var c : new Component[]{this, title, say}) Clicks.on(c, open);
        getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "open");
        getActionMap().put("open", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { open.run(); }
        });
        mark(false);
    }

    void mark(boolean v) {
        if (drawn && v == on) return;
        on = v;
        drawn = true;
        Palette p = Palette.now();
        setBackground(v ? p.wash() : p.panel());
        setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(),
                BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, v ? p.accent() : p.panel()), Look.pad(8, 9, 9, 12))));
        repaint();
    }
}
