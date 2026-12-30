package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Vong focus chi hien khi nguoi dung di bang ban phim. Bam chuot thi khong, nen nut khong bong dung co vien. */
final class KeyRing extends FocusAdapter {

    private final JComponent on;
    private boolean byKeyboard;

    KeyRing(JComponent on) {
        this.on = on;
        on.addFocusListener(this);
    }

    boolean shown() { return byKeyboard && on.isFocusOwner(); }

    @Override
    public void focusGained(FocusEvent e) {
        // quay lai tu cua so khac thi giu nhu truoc
        if (e.getCause() != FocusEvent.Cause.ACTIVATION) byKeyboard = e.getCause().name().startsWith("TRAVERSAL");
        on.repaint();
    }

    @Override
    public void focusLost(FocusEvent e) { on.repaint(); }
}
