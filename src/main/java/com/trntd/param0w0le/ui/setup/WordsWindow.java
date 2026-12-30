package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.UiState;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Dialog;

/** Cua so ke cac ten mot scan se thu tren mot API. */
final class WordsWindow {

    private final UiState state;
    private final Setup act;
    private WordsPanel open;

    WordsWindow(UiState state, Setup act) {
        this.state = state;
        this.act = act;
    }

    void open(JComponent near, ApiEntry api, ScanKind kind) {
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(near), kind.label + " on " + api.label(), Dialog.ModalityType.APPLICATION_MODAL);
        open = new WordsPanel(state, act, api, kind);
        d.setContentPane(open);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.setSize(860, 560);
        d.setLocationRelativeTo(near);
        // dung o day cho toi khi cua so dong
        d.setVisible(true);
        d.dispose();
        open = null;
    }

    void refresh() { if (open != null) open.refresh(); }
}
