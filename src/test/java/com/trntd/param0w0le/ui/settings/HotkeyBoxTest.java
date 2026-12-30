package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.Hotkey;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.kit.SearchField;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chon phim tat trong tab Settings: bam vao o roi nhan phim. */
class HotkeyBoxTest {

    private static final int CTRL_ALT = InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK;

    private interface Work { void with(Desk d, Hand h, SettingsView v) throws Exception; }

    private static void on(Work w) throws Exception {
        try (Desk d = new Desk(false)) {
            Desk.ui(() -> {
                SettingsView v = new SettingsView(d.state);
                try (Hand h = new Hand(v, 1400, 900)) {
                    // tim "hotkey" nhu nguoi dung se tim
                    Desk.find(v, SearchField.class, f -> true).setText("hotkey");
                    h.settle();
                    w.with(d, h, v);
                }
            });
        }
    }

    private static SettingRow row(SettingsView v, Hotkey k) { return Desk.find(v, SettingRow.class, r -> box(r) != null && box(r).getAccessibleContext().getAccessibleName().equals(k.label)); }

    private static HotkeyBox box(SettingRow r) { return Desk.find(r, HotkeyBox.class, b -> true); }

    /** Nhan roi tha nhu ban phim that: giu Ctrl va Alt truoc, roi moi toi chu. */
    private static void press(SettingsView v, HotkeyBox b, int held, int code) {
        for (int k : held == 0 ? new int[]{code} : new int[]{KeyEvent.VK_CONTROL, KeyEvent.VK_ALT, code}) {
            b.processKeyEvent(new KeyEvent(b, KeyEvent.KEY_PRESSED, 0, held, k, (char) k));
            v.refresh();
        }
        b.processKeyEvent(new KeyEvent(b, KeyEvent.KEY_TYPED, 0, held, KeyEvent.VK_UNDEFINED, 'x'));
        b.processKeyEvent(new KeyEvent(b, KeyEvent.KEY_RELEASED, 0, held, code, (char) code));
        v.refresh();
    }

    @Test
    void pressingKeysPicksThem() throws Exception {
        on((d, h, v) -> {
            for (Hotkey k : Hotkey.values()) assertNotNull(row(v, k), k.label);
            SettingRow r = row(v, Hotkey.QUERY);
            assertEquals("Ctrl+Alt+Q", box(r).getText());
            press(v, box(r), CTRL_ALT, KeyEvent.VK_9);
            assertEquals("Ctrl+Alt+9", box(r).getText());
            assertEquals("Ctrl+Alt+9", d.lab.settings.text("hotkey query"));
            assertEquals("", r.message());
        });
    }

    @Test
    void keysThatCannotWorkAreExplained() throws Exception {
        on((d, h, v) -> {
            SettingRow r = row(v, Hotkey.QUERY);
            press(v, box(r), CTRL_ALT, KeyEvent.VK_H);
            assertEquals("Ctrl+Alt+H is already used for Headers. Not saved, still using Ctrl+Alt+Q.", r.message());
            press(v, box(r), 0, KeyEvent.VK_J);
            assertTrue(r.message().startsWith("Hold Ctrl or Alt"), r.message());
            press(v, box(r), InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_C);
            assertTrue(r.message().startsWith("Ctrl+C is needed for editing text."), r.message());
            assertEquals("Ctrl+Alt+Q", box(r).getText());
            assertEquals("Ctrl+Alt+Q", d.lab.settings.text("hotkey query"));
            press(v, box(r), CTRL_ALT, KeyEvent.VK_J);
            assertEquals("", r.message());
        });
    }

    @Test
    void turnOffAndReset() throws Exception {
        on((d, h, v) -> {
            SettingRow r = row(v, Hotkey.HEADER);
            AbstractButton off = Desk.button(r, "Turn off");
            h.click(off, Hand.middle(off), 0, v::refresh);
            assertEquals("", d.lab.settings.text("hotkey header"));
            assertFalse(off.isEnabled());
            h.settle();
            AbstractButton reset = Desk.button(r, "Reset");
            h.click(reset, Hand.middle(reset), 0, v::refresh);
            assertEquals("Ctrl+Alt+H", box(r).getText());
            press(v, box(r), 0, KeyEvent.VK_BACK_SPACE);
            assertEquals("", d.lab.settings.text("hotkey header"));
        });
    }

    @Test
    void aProblemInBurpShowsUnderTheKey() throws Exception {
        on((d, h, v) -> {
            d.lab.settings.hotkeys().problem(Hotkey.QUERY, "Burp didn't accept Ctrl+Alt+Q.");
            v.refresh();
            assertEquals("Burp didn't accept Ctrl+Alt+Q.", row(v, Hotkey.QUERY).message());
            d.lab.settings.hotkeys().problem(Hotkey.QUERY, "");
            v.refresh();
            assertEquals("", row(v, Hotkey.QUERY).message());
        });
    }
}
