package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.Scans;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Nho scan nao hop voi API nao. Tinh lai can doc body cua API nen khong lam moi nhip ve. */
final class FitCache {

    private final SettingsStore settings;
    private final Map<ApiEntry, Map<ScanKind, String>> known = new WeakHashMap<>();
    private volatile boolean stale;

    FitCache(SettingsStore settings) {
        this.settings = settings;
        settings.onAnyChange(() -> stale = true);
    }

    /** Chi goi tren luong giao dien. Rong nghia la hop. */
    String whyNot(ApiEntry a, ScanKind k) {
        if (stale) {
            stale = false;
            known.clear();
        }
        return known.computeIfAbsent(a, x -> new EnumMap<>(ScanKind.class)).computeIfAbsent(k, x -> Scans.whyNot(k, a, settings.forApi(a, k)));
    }
}
