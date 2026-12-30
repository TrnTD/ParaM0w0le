package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsImport;
import com.trntd.param0w0le.settings.SettingsStore;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTransferTest {

    private final SettingsStore store = new SettingsStore();

    @Test
    void theQuestionBeforeAnImportNamesEverything() {
        String text = SettingsTransfer.describe(SettingsImport.read(store, "{\"shared\":{\"back off\":false,\"nope\":1}}"));
        assertTrue(text.contains("on → off") && text.contains("Skipped"), text);
    }

    @Test
    void resetAllCoversSingleScansAndTellsListenersOnce() {
        store.set(null, "thread pool size", 3);
        store.set(ScanKind.HEADER, "confirmations", 9);
        String before = store.toJson();
        int[] told = {0};
        store.onChange(() -> told[0]++);
        new SettingsTransfer(store, new JPanel(), () -> { }).resetAll();
        assertEquals(1, told[0]);
        assertEquals(8, store.number("thread pool size"));
        assertFalse(store.isChanged(ScanKind.HEADER, "confirmations"));
        store.replaceWith(before);
        assertEquals(before, store.toJson());
        assertEquals(9, store.forKind(ScanKind.HEADER).number("confirmations"));
    }
}
