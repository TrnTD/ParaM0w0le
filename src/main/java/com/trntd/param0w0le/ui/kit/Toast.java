package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.FlowLayout;
import java.awt.Point;

/**
 * Thong bao ngan tu bien mat, co the kem nut Undo. Moi luc chi hien mot cai.
 * Trong cua so chinh thi hien tren dong log, noi khac thi hien o day cua so, nen khong che request va response.
 */
public final class Toast {

    /** Cho hien thong bao cua cua so chinh. Tra ve false neu luc nay khong hien duoc. */
    public interface Strip {
        boolean say(String text, String button, Runnable action);
    }

    private static final int SHOWN_MS = 2_200;
    private static final int UNDO_MS = 8_000;
    /** Cach day cua so, de khong che thanh cuon hay hang nut cuoi. */
    private static final int ABOVE = 60;

    private static JComponent home;
    private static Strip strip;
    private static Popup open;
    private static Timer timer;

    private Toast() { }

    /** root = null khi giao dien bi go. */
    public static void home(JComponent root, Strip s) {
        home = root;
        strip = s;
        close();
    }

    public static void show(JComponent near, String text) { show(near, text, null); }

    /** Dung cho moi viec xoa: lam ngay, khong hoi, nhung cho hoan tac trong vai giay. */
    public static void undo(JComponent near, String text, Runnable undo) { show(near, text, undo); }

    private static void show(JComponent near, String text, Runnable undo) {
        close();
        if (home != null && SwingUtilities.isDescendingFrom(near, home) && strip.say(text, undo == null ? "" : "Undo", undo)) return;
        if (!near.isShowing()) return;
        JComponent root = SwingUtilities.getRootPane(near);
        Palette p = Palette.now();
        JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        box.setBackground(p.ink());
        box.setBorder(Look.pad(8, 4, 8, 4));
        box.add(Look.label(text, Look.font(), p.bg()));
        if (undo != null) box.add(button(undo));
        Point at = root.getLocationOnScreen();
        open = PopupFactory.getSharedInstance().getPopup(near, box, at.x + (root.getWidth() - box.getPreferredSize().width) / 2,
                at.y + Math.max(0, root.getHeight() - box.getPreferredSize().height - ABOVE));
        open.show();
        timer = new Timer(undo == null ? SHOWN_MS : UNDO_MS, e -> close());
        timer.setRepeats(false);
        timer.start();
    }

    private static FlatButton button(Runnable undo) {
        FlatButton b = new FlatButton("Undo", FlatButton.Style.PRIMARY, () -> {
            close();
            undo.run();
        }).small();
        b.setFocusable(false);
        return b;
    }

    private static void close() {
        if (timer != null) timer.stop();
        if (open != null) open.hide();
        timer = null;
        open = null;
    }
}
