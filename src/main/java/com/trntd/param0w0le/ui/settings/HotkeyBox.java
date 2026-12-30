package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.ui.kit.SearchField;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Set;
import java.util.function.Consumer;

/** O chon phim tat: bam vao roi nhan to hop phim muon dung, khong phai go chu. Backspace hoac Delete la tat. */
final class HotkeyBox extends SearchField {

    private static final int HELD = InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK;
    /** Cac phim van lam viec cua no: roi o, bo loi dang bao, dong cua so bang Alt+F4. */
    private static final Set<Integer> PASS = Set.of(KeyEvent.VK_TAB, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE, KeyEvent.VK_F4);
    private static final Set<Integer> HOLD = Set.of(KeyEvent.VK_CONTROL, KeyEvent.VK_ALT, KeyEvent.VK_SHIFT, KeyEvent.VK_ALT_GRAPH, KeyEvent.VK_META, KeyEvent.VK_WINDOWS, KeyEvent.VK_CAPS_LOCK);

    private final Consumer<String> pick;

    HotkeyBox(Consumer<String> pick) {
        super("", 9, null);
        this.pick = pick;
        setToolTipText("Click here and press the keys you want. Backspace turns it off");
    }

    @Override
    protected void processKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        if (e.getID() == KeyEvent.KEY_TYPED) {
            e.consume();
        } else if (PASS.contains(code)) {
            super.processKeyEvent(e);
        } else {
            e.consume();
            if (e.getID() == KeyEvent.KEY_PRESSED && !HOLD.contains(code)) pressed(code, e.getModifiersEx() & HELD);
        }
    }

    private void pressed(int code, int held) {
        if (held == 0 && (code == KeyEvent.VK_BACK_SPACE || code == KeyEvent.VK_DELETE)) {
            pick.accept("");
            return;
        }
        boolean plain = code >= KeyEvent.VK_A && code <= KeyEvent.VK_Z || code >= KeyEvent.VK_0 && code <= KeyEvent.VK_9;
        // phim la thi dua chu khong hop le, de muc cai dat noi ro phai bam gi
        pick.accept(((held & InputEvent.CTRL_DOWN_MASK) != 0 ? "Ctrl+" : "") + ((held & InputEvent.ALT_DOWN_MASK) != 0 ? "Alt+" : "")
                + ((held & InputEvent.SHIFT_DOWN_MASK) != 0 ? "Shift+" : "") + (plain ? (char) code : "?"));
    }
}
