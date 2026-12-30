package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Cua so ke moi ten da thu tren API dang mo. */
final class NamesWindow {

    private final UiState state;
    private final JComponent near;
    private final Retests retests;
    private JDialog dialog;
    private NamesPanel names;

    NamesWindow(UiState state, JComponent near) {
        this.state = state;
        this.near = near;
        this.retests = new Retests(state, near);
    }

    void open() {
        if (dialog == null) {
            dialog = new JDialog(SwingUtilities.getWindowAncestor(near));
            names = new NamesPanel(state, retests);
            JPanel all = Look.panel(Palette.now().bg());
            all.setBorder(Look.pad(10, 14, 12, 14));
            all.add(names);
            dialog.setContentPane(all);
            dialog.getRootPane().registerKeyboardAction(e -> dialog.setVisible(false), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
            dialog.setSize(820, 560);
            dialog.setLocationRelativeTo(near);
        }
        dialog.setVisible(true);
        refresh();
    }

    void refresh() {
        ApiEntry a = state.api();
        if (dialog == null || !dialog.isVisible() || a == null) return;
        String title = "Names tested on " + a.label();
        if (!title.equals(dialog.getTitle())) dialog.setTitle(title);
        names.refresh(a);
    }

    void close() {
        if (dialog != null) dialog.dispose();
        dialog = null;
    }
}
