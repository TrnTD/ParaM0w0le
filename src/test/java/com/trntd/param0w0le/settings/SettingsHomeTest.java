package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.FileState.Kind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Luu cai dat vao project va vao file. Mot project gia o day la hai Slot giu nguyen qua cac lan mo. */
class SettingsHomeTest {

    @TempDir
    Path dir;
    private final Slot project = Slot.memory();
    private final Slot link = Slot.memory();
    private final Slot old = Slot.memory();
    private EventLog log;
    private SettingsStore store;
    private SettingsHome home;

    private void open() {
        store = new SettingsStore();
        log = new EventLog();
        home = new SettingsHome(store, project, link, old, log);
        home.open();
    }

    @AfterEach
    void end() { if (home != null) home.close(); }

    private Path file() { return dir.resolve("my settings.json"); }

    /** Project dang luu ra file, voi so luong = 3. */
    private void linked() throws Exception {
        open();
        store.set(null, "thread pool size", 3);
        home.saveTo(file().toString());
        await(Kind.SAVED);
    }

    private static void until(BooleanSupplier ok, String what) throws Exception {
        for (int i = 0; i < 500 && !ok.getAsBoolean(); i++) Thread.sleep(10);
        assertTrue(ok.getAsBoolean(), what);
    }

    private void await(Kind k) throws Exception { until(() -> home.file().kind() == k, "file is " + k + " but was " + home.file()); }

    private int inFile() throws IOException {
        SettingsStore s = new SettingsStore();
        SettingsImport in = SettingsImport.read(s, Files.readString(file()));
        assertNotNull(in.json(), "file is readable");
        s.replaceWith(in.json());
        return s.number("thread pool size");
    }

    private long said(LogLevel level) { return log.snapshot().stream().filter(e -> e.level() == level).count(); }

    @Test
    void everyChangeGoesToTheProjectAndTheFile() throws Exception {
        linked();
        assertEquals(3, inFile());
        store.set(null, "thread pool size", 4);
        store.set(null, "thread pool size", 5);
        assertTrue(project.get().contains("\"5\""), project.get());
        until(() -> {
            try {
                return inFile() == 5;
            } catch (IOException e) {
                return false;
            }
        }, "file follows");
        home.close();
        open();
        assertEquals(file().toString(), home.file().path());
        assertEquals(5, store.number("thread pool size"));
        await(Kind.SAVED);
        assertEquals(0, said(LogLevel.WARNING));
        try (var left = Files.list(dir)) {
            assertEquals(1, left.count(), "no temp file is left");
        }
    }

    @Test
    void theLastChangeIsWrittenOnUnload() throws Exception {
        linked();
        store.set(null, "thread pool size", 6);
        home.close();
        assertEquals(6, inFile());
    }

    @Test
    void closingRightAfterOpeningIsSafeToo() throws Exception {
        linked();
        home.close();
        open();
        store.set(null, "thread pool size", 7);
        home.close();
        assertEquals(7, inFile());
    }

    @Test
    void aFileChangedElsewhereIsShownAndNothingIsTouched() throws Exception {
        linked();
        home.close();
        Files.writeString(file(), "{\"shared\":{\"thread pool size\":\"9\"}}");
        open();
        await(Kind.DIFFERENT);
        assertEquals(3, store.number("thread pool size"));
        assertEquals(java.util.List.of("Threads: 3 → 9"), home.file().found().changes());
        assertEquals(1, said(LogLevel.WARNING));
        store.set(null, "back off", false);
        home.close();
        assertEquals(9, inFile(), "still waiting for a choice");
        assertTrue(project.get().contains("back off"));
    }

    @Test
    void aFileChangedWhileOpenIsNotOverwritten() throws Exception {
        linked();
        Files.writeString(file(), "{\"shared\":{\"thread pool size\":\"9\"}}");
        store.set(null, "back off", false);
        await(Kind.DIFFERENT);
        assertEquals(9, inFile());
        home.overwriteFile();
        await(Kind.SAVED);
        assertEquals(3, inFile());
        store.set(null, "thread pool size", 4);
        home.close();
        assertEquals(4, inFile());
    }

    @Test
    void overwritingCanBeUndoneByteForByte() throws Exception {
        linked();
        String hand = "{ \"shared\": {\"thread pool size\": 9, \"nope\": 1} }";
        Files.writeString(file(), hand);
        home.checkFile();
        await(Kind.DIFFERENT);
        FileState was = home.file();
        home.overwriteFile();
        await(Kind.SAVED);
        home.putFileBack(was);
        await(Kind.DIFFERENT);
        assertEquals(hand, Files.readString(file()));
    }

    @Test
    void pickingAFileWithOtherSettingsAsksFirst() throws Exception {
        Files.writeString(file(), "{\"shared\":{\"thread pool size\":\"9\"}}");
        open();
        home.saveTo(file().toString());
        await(Kind.DIFFERENT);
        assertEquals(8, store.number("thread pool size"));
        assertEquals(9, inFile());
    }

    @Test
    void aMissingFileIsReportedAndCanBeWrittenAgain() throws Exception {
        linked();
        home.close();
        Files.delete(file());
        open();
        await(Kind.MISSING);
        store.set(null, "back off", false);
        Thread.sleep(600);
        assertFalse(Files.exists(file()));
        assertEquals(1, said(LogLevel.WARNING));
        home.overwriteFile();
        await(Kind.SAVED);
        assertEquals(3, inFile());
    }

    @Test
    void aBrokenFileIsLeftAlone() throws Exception {
        linked();
        home.close();
        Files.writeString(file(), "{\"shared\":{\"thread pool size\":");
        open();
        await(Kind.BROKEN);
        store.set(null, "thread pool size", 4);
        home.close();
        assertEquals("{\"shared\":{\"thread pool size\":", Files.readString(file()));
        assertEquals(4, store.number("thread pool size"));
    }

    @Test
    void aFileThatCantBeWrittenIsReportedOnceAndTriedAgain() throws Exception {
        Path wall = Files.writeString(dir.resolve("wall"), "a file where a folder should be");
        open();
        home.saveTo(wall.resolve("s.json").toString());
        await(Kind.FAILED);
        assertTrue(home.file().problem().startsWith("Couldn't write the file."), home.file().problem());
        store.set(null, "thread pool size", 4);
        Thread.sleep(600);
        store.set(null, "thread pool size", 5);
        Thread.sleep(600);
        assertEquals(1, said(LogLevel.ERROR));
        Files.delete(wall);
        home.checkFile();
        await(Kind.SAVED);
        assertTrue(Files.readString(wall.resolve("s.json")).contains("\"5\""));
    }

    @Test
    void afterStoppingTheFileIsLeftAsItIs() throws Exception {
        linked();
        home.stopSavingToFile();
        assertNull(link.get());
        store.set(null, "thread pool size", 4);
        home.close();
        assertEquals(3, inFile());
        open();
        assertEquals(Kind.NONE, home.file().kind());
        assertEquals(4, store.number("thread pool size"));
    }

    @Test
    void oldSharedSettingsAreOfferedNotApplied() {
        old.set("{\"shared\":{\"thread pool size\":\"3\"},\"" + ScanKind.HEADER.id + "\":{\"confirmations\":\"9\"}}");
        open();
        assertEquals(8, store.number("thread pool size"));
        assertEquals(2, home.old().offer().changes().size());
        store.replaceWith(home.old().offer().json());
        assertNull(home.old().offer(), "already the same");
        store.reset(null, "thread pool size");
        Runnable undo = home.old().delete();
        assertNull(old.get());
        assertNull(home.old().offer());
        undo.run();
        assertNotNull(old.get());
        assertEquals(1, home.old().offer().changes().size());
    }

    @Test
    void oldSettingsThatChangeNothingAreNotMentioned() {
        for (String s : new String[]{"{\"shared\":{}}", "{\"shared\":{\"thread pool size\":\"8\"}}", "rubbish", ""}) {
            old.set(s);
            open();
            assertNull(home.old().offer(), s);
        }
    }

    @Test
    void unreadableProjectSettingsAreReported() {
        project.set("{broken");
        open();
        assertEquals(8, store.number("thread pool size"));
        assertEquals(1, said(LogLevel.WARNING));
    }

    @Test
    void aProjectThatCantBeSavedIsReportedOnce() {
        store = new SettingsStore();
        log = new EventLog();
        boolean[] full = {true};
        home = new SettingsHome(store, new Slot() {
            @Override
            public String get() { return null; }

            @Override
            public void set(String text) { if (full[0]) throw new IllegalStateException("disk full"); }
        }, link, old, log);
        home.open();
        store.set(null, "thread pool size", 4);
        store.set(null, "thread pool size", 5);
        assertEquals("disk full.", home.problem());
        assertEquals(1, said(LogLevel.ERROR));
        full[0] = false;
        store.set(null, "thread pool size", 6);
        assertEquals("", home.problem());
    }

    @Test
    void theFileCanBeEditedByHand() {
        open();
        store.set(null, "thread pool size", 3);
        store.set(ScanKind.HEADER, "confirmations", 9);
        assertEquals("""
                {
                  "app": "ParaM0w0le settings",
                  "shared": {
                    "thread pool size": "3"
                  },
                  "%s": {
                    "confirmations": "9"
                  }
                }
                """.formatted(ScanKind.HEADER.id), SettingsImport.write(store));
    }
}
