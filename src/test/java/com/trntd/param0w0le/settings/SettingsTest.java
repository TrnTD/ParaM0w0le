package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    private static final Pattern READ = Pattern.compile("\\b(?:on|number|text)\\(\"([^\"]+)\"\\)");

    /** Muc nao khong ai doc la muc hien ra cho vui, muc nao doc ma khong co trong danh muc se gay loi luc chay. */
    @Test
    void everySettingIsUsedAndEveryUsedSettingExists() throws IOException {
        Set<String> used = new TreeSet<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java") && !f.toString().replace('\\', '/').contains("/ui/")).toList()) {
                Matcher m = READ.matcher(Files.readString(p));
                while (m.find()) used.add(m.group(1));
            }
        }
        Set<String> known = new TreeSet<>();
        SettingsCatalog.all().forEach(s -> known.add(s.key()));
        Set<String> missing = new TreeSet<>(used);
        missing.removeAll(known);
        known.removeAll(used);
        assertEquals("[] []", missing + " " + known, "missing from the catalog, then never used");
    }

    @Test
    void ownValueWinsOverSharedValue() {
        SettingsStore s = new SettingsStore();
        s.set(null, "confirmations", 7);
        s.set(ScanKind.HEADER, "confirmations", 9);
        assertEquals(9, s.forKind(ScanKind.HEADER).number("confirmations"));
        assertEquals(7, s.forKind(ScanKind.QUERY).number("confirmations"));
        s.reset(ScanKind.HEADER, "confirmations");
        assertEquals(7, s.forKind(ScanKind.HEADER).number("confirmations"));
    }

    @Test
    void survivesSaveAndLoad() {
        SettingsStore a = new SettingsStore();
        a.set(null, "canary", "quote\" and \\ slash");
        a.set(null, "thread pool size", 3);
        a.set(ScanKind.COOKIE, "use bonus wordlist", true);
        SettingsStore b = new SettingsStore();
        b.load(a.toJson());
        assertEquals("quote\" and \\ slash", b.text("canary"));
        assertEquals(3, b.number("thread pool size"));
        assertTrue(b.forKind(ScanKind.COOKIE).on("use bonus wordlist"));
        assertFalse(b.on("use bonus wordlist"));
        b.load("not json");
        assertEquals(3, b.number("thread pool size"));
    }

    @Test
    void keepsNumbersInRange() {
        SettingsStore s = new SettingsStore();
        s.set(null, "thread pool size", "5000");
        assertEquals(100, s.number("thread pool size"));
        s.set(null, "thread pool size", "abc");
        assertEquals(8, s.number("thread pool size"));
    }
}
