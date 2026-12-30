package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.ui.UiState;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Consumer;

/** Cua so Set up scans. De mo trong luc bam bang phia sau, va an di khi tab APIs khong hien. */
public final class SetupWindow {

    private static final int WIDTH = 1180;
    private static final int HEIGHT = 640;
    /** Cho nguoi dung da dat cua so, giu qua lan dung lai giao dien. */
    static Rectangle last;

    private final UiState state;
    private final JComponent near;
    private final SetupPanel panel;
    private JDialog dialog;

    public SetupWindow(UiState state, Setup act, JComponent near, Consumer<JComponent> more, Runnable clearTicks) {
        this.state = state;
        this.near = near;
        this.panel = new SetupPanel(state, act, more, clearTicks);
    }

    public void open() {
        if (state.chosen().isEmpty()) return;
        if (!state.setupOpen) panel.settings.toTop();
        state.setupOpen = true;
        show(true);
    }

    /** Tab APIs vua hien hay vua bi che. */
    public void follow(boolean showing) {
        if (showing && state.setupOpen) show(false); else if (!showing && dialog != null) dialog.setVisible(false);
    }

    private void show(boolean focus) {
        if (state.chosen().isEmpty() || !near.isShowing()) return;
        if (dialog == null) make();
        panel.refresh();
        dialog.setAutoRequestFocus(focus);
        dialog.setVisible(true);
        if (focus) dialog.toFront();
    }

    private void make() {
        Window owner = SwingUtilities.getWindowAncestor(near);
        // cua so chu cua JDialog chi duoc la Frame hoac Dialog
        while (!(owner instanceof Frame || owner instanceof Dialog) && owner.getOwner() != null) owner = owner.getOwner();
        dialog = new JDialog(owner, "Set up scans");
        dialog.setContentPane(panel);
        dialog.setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) { state.setupOpen = false; }
        });
        dialog.getRootPane().registerKeyboardAction(e -> {
            state.setupOpen = false;
            dialog.setVisible(false);
        }, KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setBounds(last != null ? last : place(owner));
    }

    /** Giua man hinh theo chieu ngang, lech xuong duoi de van thay bang API. */
    private static Rectangle place(Window owner) {
        Rectangle screen = owner.getGraphicsConfiguration().getBounds();
        Point at = owner.getLocationOnScreen();
        int w = Math.min(WIDTH, screen.width - 40);
        int h = Math.min(HEIGHT, screen.height - 100);
        int x = Math.clamp(at.x + (owner.getWidth() - w) / 2, screen.x, screen.x + screen.width - w);
        int y = Math.clamp(at.y + owner.getHeight() * 3 / 10, screen.y, screen.y + screen.height - h - 50);
        return new Rectangle(x, y, w, h);
    }

    public void refresh() {
        if (dialog == null || !dialog.isVisible()) return;
        last = dialog.getBounds();
        if (state.chosen().isEmpty()) dialog.setVisible(false); else panel.refresh();
    }

    public void close() {
        if (dialog != null) dialog.dispose();
        dialog = null;
    }
}
