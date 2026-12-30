package com.trntd.param0w0le.burp;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.DemoSite;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cai dat cua project nao nam trong project do. Preferences cua Burp thi chung cho moi project. */
class ProjectSettingsTest {

    /** Moi project mot file rieng, nhung cung mot Preferences. */
    private final Map<String, String> shared = new ConcurrentHashMap<>();
    private final List<BurpLink> open = new ArrayList<>();

    private SettingsStore open(FakeProject project) {
        FakeBurp burp = new FakeBurp(DemoSite.site(), true);
        burp.preferences = shared;
        burp.project = project;
        SettingsStore s = new SettingsStore();
        open.add(new BurpLink(burp.api(), s, new EventLog()));
        return s;
    }

    private void closeAll() {
        open.forEach(BurpLink::close);
        open.clear();
    }

    @AfterEach
    void end() { closeAll(); }

    @Test
    void twoProjectsNeverSeeEachOthersSettings() {
        FakeProject one = new FakeProject();
        FakeProject two = new FakeProject();
        SettingsStore a = open(one);
        a.set(null, "thread pool size", 3);
        a.set(ScanKind.HEADER, "confirmations", 9);
        closeAll();
        SettingsStore b = open(two);
        assertEquals(8, b.number("thread pool size"));
        assertFalse(b.isChanged(ScanKind.HEADER, "confirmations"));
        b.set(null, "thread pool size", 20);
        closeAll();
        SettingsStore again = open(one);
        assertEquals(3, again.number("thread pool size"));
        assertEquals(9, again.value(ScanKind.HEADER, "confirmations"));
        assertTrue(shared.isEmpty(), "nothing goes to the shared preferences: " + shared);
    }

    @Test
    void savingApisDoesNotDeleteTheSettings() {
        FakeProject p = new FakeProject();
        SettingsStore a = open(p);
        a.set(null, "thread pool size", 3);
        // lan mo sau doc het khoa trong file, roi don nhung khoa la
        closeAll();
        open(p);
        closeAll();
        shared.clear();
        assertEquals(3, open(p).number("thread pool size"));
    }

    @Test
    void settingsAreSavedEvenWhenApisAreNot() {
        FakeProject p = new FakeProject();
        SettingsStore a = open(p);
        a.set(null, "save in project", false);
        a.set(null, "thread pool size", 3);
        closeAll();
        shared.clear();
        open(p);
        closeAll();
        SettingsStore again = open(p);
        assertFalse(again.on("save in project"));
        assertEquals(3, again.number("thread pool size"));
    }

    /** Duong dan nam trong project, nen project khac khong ghi vao file nay. */
    @Test
    void theFileIsRememberedByTheProjectAndGetsTheLastChange(@TempDir Path dir) throws Exception {
        FakeProject p = new FakeProject();
        Path file = dir.resolve("s.json");
        SettingsStore a = open(p);
        a.home().saveTo(file.toString());
        a.set(null, "thread pool size", 3);
        closeAll();
        assertTrue(Files.readString(file).contains("\"thread pool size\": \"3\""));
        SettingsStore other = open(new FakeProject());
        other.set(null, "thread pool size", 20);
        closeAll();
        open(p).set(null, "thread pool size", 4);
        closeAll();
        assertTrue(Files.readString(file).contains("\"thread pool size\": \"4\""));
    }

    @Test
    void settingsLeftByTheOldVersionAreNotApplied() {
        shared.put("param0w0le.settings", "{\"shared\":{\"thread pool size\":\"3\"}}");
        assertEquals(8, open(new FakeProject()).number("thread pool size"));
        assertEquals(1, shared.size(), "still there until the user decides");
    }
}
