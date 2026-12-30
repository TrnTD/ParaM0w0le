package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.Desk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bo scan mac dinh chi dung cho API moi, khong bao gio dung vao API da co. */
class UsualKindsTest {

    @Test
    void ticksAndOrderAreKeptInTheOrderPicked() {
        SettingsStore store = new SettingsStore();
        store.usualScans(List.of(ScanKind.QUERY));
        UsualKinds k = new UsualKinds(store, () -> { });
        k.tick(ScanKind.HEADER);
        k.tick(ScanKind.COOKIE);
        k.move(ScanKind.COOKIE, -1);
        assertEquals(List.of(ScanKind.QUERY, ScanKind.COOKIE, ScanKind.HEADER), store.usualScans());
        assertEquals("2", k.face(ScanKind.COOKIE).number());
        k.move(ScanKind.QUERY, -1);
        k.tick(ScanKind.QUERY);
        assertEquals(List.of(ScanKind.COOKIE, ScanKind.HEADER), store.usualScans());
    }

    @Test
    void apisAlreadyInTheListAreLeftAlone() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            new UsualKinds(d.lab.settings, () -> { }).tick(ScanKind.SSRF);
            for (ApiEntry a : d.apis) assertEquals(List.of(ScanKind.QUERY), a.kinds());
            assertTrue(d.lab.settings.usualScans().contains(ScanKind.SSRF));
        }
    }
}
