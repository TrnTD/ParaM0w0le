package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ScanKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class SettingsImportTest {

    private final SettingsStore store = new SettingsStore();

    @Test
    void exportedFileComesBackTheSame() {
        store.set(null, "canary", "a\"b\\ é");
        store.set(ScanKind.COOKIE, "confirmations", 9);
        SettingsStore other = new SettingsStore();
        other.set(null, "back off", false);
        SettingsImport in = SettingsImport.read(other, SettingsImport.write(store));
        assertEquals(List.of(), in.skipped());
        assertEquals(List.of("Slow down on 429 or 503: off → on", "Marker value: zwrtxqva → a\"b\\ é", "Repeats to confirm a find, only for Cookies: shared value → 9"),
                in.changes().stream().sorted(java.util.Comparator.comparing((String s) -> !s.startsWith("Slow")).thenComparing(s -> s.startsWith("Repeats"))).toList());
        other.replaceWith(in.json());
        assertEquals(store.toJson(), other.toJson());
        assertEquals(List.of(), SettingsImport.read(other, SettingsImport.write(store)).changes());
    }

    @Test
    void badValuesAreNamedAndSkipped() {
        SettingsImport in = SettingsImport.read(store, "\ufeff{\"shared\":{\"thread pool size\":900,\"back off\":false,\"nope\":\"1\",\"filter HTTP\":\"maybe\",\"confirmations\":[1]},\"moon\":{}}");
        assertEquals(List.of("Slow down on 429 or 503: on → off"), in.changes());
        assertEquals(List.of("Threads: Enter a whole number from 1 to 100.", "nope: there is no such setting", "HTTPS only: Use true or false.",
                "Repeats to confirm a find: This value can't be read.", "moon: there is no such scan"), in.skipped());
    }

    @Test
    void otherFilesAreRefused() {
        for (String s : List.of("", "hello", "[]", "{\"a\":1}", "{\"shared\":1}")) assertNull(SettingsImport.read(store, s).json(), s);
    }

    @Test
    void loadingADefaultValueDoesNotCountAsChanged() {
        store.load("{\"shared\":{\"thread pool size\":\"8\",\"canary\":\"abc\"}}");
        assertFalse(store.isChanged(null, "thread pool size"));
        assertEquals(1, store.sharedCount());
    }
}
