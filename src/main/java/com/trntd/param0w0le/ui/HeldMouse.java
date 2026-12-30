package com.trntd.param0w0le.ui;

import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.function.LongSupplier;

/**
 * Biet nguoi dung co dang giu nut chuot trong tab hay khong. Cap nhat giao dien giua luc nhan va luc tha
 * thi dong dang bam bi doi, nut dang bam bi dung lai, va lan bam do mat.
 */
final class HeldMouse implements AWTEventListener {

    private static final int ANY_BUTTON = InputEvent.BUTTON1_DOWN_MASK | InputEvent.BUTTON2_DOWN_MASK | InputEvent.BUTTON3_DOWN_MASK;
    /** Lau nhu vay ma khong co su kien nao thi coi nhu da lo mat luc tha, de giao dien khong dung im mai. */
    static final long FORGET_MS = 5_000;

    private final Component tab;
    private final Runnable onRelease;
    private final LongSupplier clock;
    private boolean held;
    private long last;

    HeldMouse(Component tab, Runnable onRelease) { this(tab, onRelease, () -> System.nanoTime() / 1_000_000); }

    HeldMouse(Component tab, Runnable onRelease, LongSupplier clock) {
        this.tab = tab;
        this.onRelease = onRelease;
        this.clock = clock;
        Toolkit.getDefaultToolkit().addAWTEventListener(this, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }

    /** Phai goi khi tab bi go, vi Toolkit la cua ca Burp. */
    void close() { Toolkit.getDefaultToolkit().removeAWTEventListener(this); }

    boolean held() {
        if (held && clock.getAsLong() - last > FORGET_MS) held = false;
        return held;
    }

    @Override
    public void eventDispatched(AWTEvent event) {
        if (!(event instanceof MouseEvent e)) return;
        if (e.getID() == MouseEvent.MOUSE_PRESSED) {
            if (!SwingUtilities.isDescendingFrom(e.getComponent(), tab)) return;
            held = true;
            last = clock.getAsLong();
        } else if (held && e.getID() != MouseEvent.MOUSE_CLICKED) {
            last = clock.getAsLong();
            // con giu nut khac, hoac dang keo. Su kien khong kem nut nao nghia la da tha, ke ca khi tha o ngoai Burp
            if ((e.getModifiersEx() & ANY_BUTTON) != 0) return;
            held = false;
            // ham nay chay truoc khi bang nhan duoc su kien tha, nen cho no xu ly xong
            SwingUtilities.invokeLater(onRelease);
        }
    }
}
