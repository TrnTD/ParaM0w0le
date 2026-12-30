package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.PathSetting;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Switch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingRowTest {

    private final SettingsStore store = new SettingsStore();

    private static <T extends Component> T find(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            T t = c instanceof Container k ? find(k, type, ok) : null;
            if (t != null) return t;
        }
        return null;
    }

    private SettingRow row(ScanKind kind, String key) { return new SettingRow(com.trntd.param0w0le.settings.Level.shared(store, kind), SettingsCatalog.get(key)); }

    private static SearchField field(Container r) { return find(r, SearchField.class, f -> true); }

    private static AbstractButton button(Container r, String text) { return find(r, AbstractButton.class, b -> b.getText() != null && b.getText().startsWith(text)); }

    private static void enter(SettingRow r, String text) {
        field(r).setText(text);
        field(r).postActionEvent();
    }

    @Test
    void numberOutsideTheRangeIsExplainedAndNotSaved() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingRow r = row(null, "thread pool size");
            enter(r, "500");
            assertEquals(8, store.number("thread pool size"));
            assertEquals("Enter a whole number from 1 to 100. Not saved, still using 8.", r.message());
            r.refresh();
            assertEquals("500", field(r).getText(), "typed text stays so it can be fixed");
            field(r).setText("50");
            assertEquals("", r.message());
            field(r).postActionEvent();
            assertEquals(50, store.number("thread pool size"));
            for (String bad : new String[]{"", "abc", "1.5", "99999999999999999999"}) {
                enter(r, bad);
                assertTrue(r.message().startsWith("Enter a whole number"), bad);
            }
            assertEquals(50, store.number("thread pool size"));
            field(r).getActionMap().get("clear").actionPerformed(new ActionEvent(r, 0, ""));
            assertEquals("50", field(r).getText());
            assertEquals("", r.message());
        });
    }

    @Test
    void numbersMayBeTypedTheWayTheyAreShown() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            enter(row(null, "log max requests"), " 20,000 ");
            assertEquals(20_000, store.number("log max requests"));
            enter(row(null, "force bucketsize"), "-1");
            assertEquals(-1, store.number("force bucketsize"));
        });
    }

    /** Bam ra ngoai bang Speed: cua so mat focus nen Java bao la mat focus tam thoi. */
    @Test
    void leavingTheWindowSavesWhatWasTyped() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingRow r = row(null, "response timeout");
            field(r).setText("25");
            leave(r);
            assertEquals(25, store.number("response timeout"));
            assertTrue(field(r).showingSaved());
            enter(r, "9999");
            assertEquals(25, store.number("response timeout"));
        });
    }

    @Test
    void typingIsSavedAfterAShortPauseAndEscBringsTheOldValueBack() throws Exception {
        SettingRow[] r = new SettingRow[1];
        SwingUtilities.invokeAndWait(() -> {
            r[0] = row(null, "response timeout");
            field(r[0]).setText("2");
            field(r[0]).setText("25");
            assertEquals(10, store.number("response timeout"), "not while still typing");
        });
        for (int i = 0; i < 300 && store.number("response timeout") == 10; i++) Thread.sleep(10);
        assertEquals(25, store.number("response timeout"));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(field(r[0]).showingSaved());
            field(r[0]).setText("9999");
        });
        String[] said = {""};
        for (int i = 0; i < 300 && said[0].isEmpty(); i++) {
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> said[0] = r[0].message());
        }
        assertTrue(said[0].endsWith("Not saved, still using 25."), said[0]);
        SwingUtilities.invokeAndWait(() -> {
            field(r[0]).getActionMap().get("clear").actionPerformed(new ActionEvent(r[0], 0, ""));
            assertEquals("", r[0].message());
            assertEquals("10", field(r[0]).getText(), "the value from before typing");
            assertEquals(10, store.number("response timeout"));
            assertFalse(store.isChanged(null, "response timeout"));
        });
    }

    private static void leave(SettingRow r) {
        FocusEvent e = new FocusEvent(field(r), FocusEvent.FOCUS_LOST, true);
        for (FocusListener l : field(r).getFocusListeners()) l.focusLost(e);
    }

    /** Moi nhip ve lai khong duoc tao lai o nhap, khong thi mat focus va mat chu. */
    @Test
    void controlsAreKeptWhenTheValueChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingRow r = row(ScanKind.HEADER, "confirmations");
            SearchField f = field(r);
            assertFalse(button(r, "Changed, use the default").isVisible());
            enter(r, "9");
            assertSame(f, field(r));
            assertTrue(button(r, "Changed, use the default").isVisible());
            assertEquals(9, store.forKind(ScanKind.HEADER).number("confirmations"));
            button(r, "Changed, use the default").doClick(0);
            assertEquals("5", f.getText());
            store.set(null, "confirmations", 7);
            r.refresh();
            assertEquals("7", f.getText());
        });
    }

    @Test
    void switchesFollowTheStore() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingRow r = row(null, "back off");
            Switch s = find(r, Switch.class, x -> true);
            assertTrue(s.isSelected());
            s.doClick(0);
            assertFalse(store.on("back off"));
            button(r, "Reset").doClick(0);
            assertTrue(s.isSelected() && store.on("back off"));
        });
    }

    @Test
    void pathsAreChecked(@TempDir Path dir) throws Exception {
        Path list = Files.writeString(dir.resolve("words.txt"), "a\n");
        assertEquals("There is no file at this path.", PathSetting.WORDLIST.problem(dir.resolve("none").toString(), true));
        assertEquals("This is a folder. Pick a text file.", PathSetting.WORDLIST.problem(dir.toString(), true));
        assertEquals("Turn on \"Your own wordlist\" to use this file.", PathSetting.WORDLIST.problem(list.toString(), false));
        assertEquals("", PathSetting.WORDLIST.problem(list.toString(), true));
        assertEquals("Your own wordlist is on, but no file is picked.", PathSetting.WORDLIST.problem("", true));
        assertEquals("", PathSetting.SUBDOMAINS.problem("", true));
        assertEquals("", PathSetting.PER_DOMAIN.problem(dir + "/$domain.txt", true));
        assertTrue(PathSetting.PER_DOMAIN.problem(dir + "/none/$domain", true).startsWith("There is no folder"));
        assertTrue(PathSetting.PER_DOMAIN.problem(list.toString(), true).startsWith("Put $domain in the path"));
        SettingRow[] r = new SettingRow[1];
        SwingUtilities.invokeAndWait(() -> {
            r[0] = row(null, "custom wordlist path");
            // Windows them dau nhay khi chep duong dan
            enter(r[0], "\"" + dir.resolve("gone.txt") + "\"");
            assertEquals(dir.resolve("gone.txt").toString(), store.text("custom wordlist path"));
        });
        String[] said = {""};
        for (int i = 0; i < 200 && said[0].isEmpty(); i++) {
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> said[0] = r[0].message());
        }
        assertEquals("There is no file at this path.", said[0]);
    }

    @Test
    void changedOnlyAlsoShowsValuesOfSingleScans() throws Exception {
        store.set(ScanKind.HEADER, "confirmations", 9);
        store.set(null, "thread pool size", 3);
        SwingUtilities.invokeAndWait(() -> {
            SettingsList l = new SettingsList(store);
            l.fill(null, "", true);
            assertEquals(2, count(l));
            l.fill(null, "headers repeats", true);
            assertEquals(1, count(l));
            l.fill(null, "size thread", false);
            assertEquals(1, count(l));
            l.fill(ScanKind.HEADER, "", true);
            assertEquals(1, count(l));
        });
    }

    private static long count(Container c) { return java.util.Arrays.stream(c.getComponents()).filter(SettingRow.class::isInstance).count(); }
}
