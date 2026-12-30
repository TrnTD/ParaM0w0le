package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.settings.FileState.Kind;
import com.trntd.param0w0le.settings.SettingsHome;
import com.trntd.param0w0le.settings.SettingsImport;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.settings.Slot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.trntd.param0w0le.support.Desk.button;
import static com.trntd.param0w0le.support.Desk.find;
import static com.trntd.param0w0le.support.Desk.ui;
import static com.trntd.param0w0le.support.Desk.until;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Phan "luu o dau" cua tab Settings, bam nut nhu nguoi dung. */
class SavedWhereTest {

    @TempDir
    Path dir;
    private final SettingsStore store = new SettingsStore();
    private final Slot old = Slot.memory();
    private String pick;
    private SettingsHome home;
    private HomeActions act;
    private SavedWhere view;
    /** Dong chu tren thanh cong cu va phan thong bao ben duoi. */
    private final JPanel page = new JPanel();

    private Path file() { return dir.resolve("s.json"); }

    @BeforeEach
    void show() throws Exception {
        old.set("{\"shared\":{\"confirmations\":\"9\"}}");
        home = new SettingsHome(store, Slot.memory(), Slot.memory(), old, new EventLog());
        home.open();
        JPanel near = new JPanel();
        act = new HomeActions(home, new SettingsTransfer(store, near, () -> { }), near, now -> pick);
        ui(() -> {
            view = new SavedWhere(home, act);
            page.add(view.line());
            page.add(view);
        });
    }

    @AfterEach
    void end() { home.close(); }

    private boolean says(String text) {
        return find(page, JTextArea.class, t -> t.getText().contains(text) && shown(t)) != null
                || find(page, JLabel.class, t -> t.getText() != null && t.getText().contains(text) && shown(t)) != null;
    }

    private boolean shown(java.awt.Component c) {
        for (java.awt.Component x = c; x != page; x = x.getParent()) if (!x.isVisible()) return false;
        return true;
    }

    private AbstractButton visible(String text) {
        AbstractButton b = button(page, text);
        return b != null && shown(b) ? b : null;
    }

    private void await(Kind k) throws Exception {
        until(() -> {
            boolean yes = home.file().kind() == k;
            view.refresh();
            return yes;
        });
    }

    @Test
    void savingToAFileAndStopping() throws Exception {
        ui(() -> {
            assertTrue(says("Saved in this Burp project only"));
            assertNull(visible("Stop saving to the file"));
            button(page, "Also save to a file").doClick(0);
            assertEquals(Kind.NONE, home.file().kind(), "Cancel changes nothing");
            pick = file().toString();
            button(page, "Also save to a file").doClick(0);
        });
        await(Kind.SAVED);
        assertTrue(Files.exists(file()));
        ui(() -> {
            assertTrue(says("Saved in this Burp project and in ") && says(file().getFileName().toString()));
            visible("Stop saving to the file").doClick(0);
            assertNull(visible("Stop saving to the file"));
            assertFalse(says(file().toString()));
        });
        assertTrue(Files.exists(file()));
    }

    @Test
    void theFilesValuesCanBeUsedAndUndone() throws Exception {
        String hand = "{\"shared\":{\"thread pool size\":3,\"back off\":false,\"nope\":1}}";
        Files.writeString(file(), hand);
        pick = file().toString();
        ui(() -> button(page, "Also save to a file").doClick(0));
        await(Kind.DIFFERENT);
        ui(() -> {
            assertTrue(says("Threads: 8 → 3") && says("Can't be used: nope"));
            assertNotNull(visible("Overwrite the file"));
        });
        Runnable[] undo = new Runnable[1];
        ui(() -> undo[0] = act.useFile());
        await(Kind.SAVED);
        assertEquals(3, store.number("thread pool size"));
        assertFalse(Files.readString(file()).contains("nope"));
        ui(() -> assertNull(visible("Overwrite the file")));
        ui(undo[0]::run);
        await(Kind.DIFFERENT);
        assertEquals(8, store.number("thread pool size"));
        assertEquals(hand, Files.readString(file()));
        // nhip ghi dang cho khong duoc de len file vua tra lai
        Thread.sleep(600);
        assertEquals(hand, Files.readString(file()));
    }

    @Test
    void theFileCanBeOverwrittenAndUndone() throws Exception {
        Files.writeString(file(), "not settings");
        pick = file().toString();
        ui(() -> button(page, "Also save to a file").doClick(0));
        await(Kind.BROKEN);
        Runnable[] undo = new Runnable[1];
        ui(() -> {
            assertTrue(says("isn't a ParaM0w0le settings file"));
            assertNull(visible("Use the file's values"));
            undo[0] = act.overwriteFile();
        });
        await(Kind.SAVED);
        assertTrue(SettingsImport.read(store, Files.readString(file())).same());
        ui(undo[0]::run);
        await(Kind.BROKEN);
        assertEquals("not settings", Files.readString(file()));
    }

    @Test
    void settingsOfThePreviousVersionCanBeUsedOrDeleted() throws Exception {
        ui(() -> {
            assertEquals(5, store.number("confirmations"));
            assertTrue(says("Repeats to confirm a find: 5 → 9"));
            Runnable undo = act.useOld();
            view.refresh();
            assertEquals(9, store.number("confirmations"));
            assertNull(visible("Use them in this project"));
            undo.run();
            view.refresh();
            assertEquals(5, store.number("confirmations"));
            undo = act.deleteOld();
            view.refresh();
            assertNull(old.get());
            assertNull(visible("Delete them"));
            undo.run();
            view.refresh();
            assertNotNull(old.get());
            visible("Delete them").doClick(0);
            assertNull(visible("Delete them"));
        });
    }
}
