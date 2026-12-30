package com.trntd.param0w0le.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.persistence.PersistedObject;
import burp.api.montoya.persistence.Preferences;
import com.trntd.param0w0le.settings.Slot;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Cac cho luu cai dat trong Burp. Project nao giu cai dat cua project do. */
final class SettingsSlots {

    private static final String VALUES = "settings";
    private static final String FILE = "settings.file";
    /** Khoa cua ban truoc, nam trong Preferences la cho chung cua moi project. Chi doc va xoa, khong ghi gi moi. */
    private static final String OLD = "param0w0le.settings";

    /** Phim tat dung chung cho moi project, vi phim trung voi extension khac thi project nao cung trung. */
    private static final String HOTKEYS = "param0w0le.hotkeys";

    private SettingsSlots() { }

    static Slot values(MontoyaApi api) { return inProject(api.persistence().extensionData(), VALUES); }

    static Slot file(MontoyaApi api) { return inProject(api.persistence().extensionData(), FILE); }

    static Slot old(MontoyaApi api) { return everywhere(api.persistence().preferences(), OLD); }

    static Slot hotkeys(MontoyaApi api) { return everywhere(api.persistence().preferences(), HOTKEYS); }

    private static Slot everywhere(Preferences p, String key) {
        return slot(() -> p.getString(key), t -> p.setString(key, t), () -> p.deleteString(key));
    }

    private static Slot inProject(PersistedObject data, String key) {
        return slot(() -> data.getString(key), t -> data.setString(key, t), () -> data.deleteString(key));
    }

    private static Slot slot(Supplier<String> get, Consumer<String> set, Runnable delete) {
        return new Slot() {
            @Override
            public String get() { return get.get(); }

            @Override
            public void set(String text) { if (text == null) delete.run(); else set.accept(text); }
        };
    }
}
