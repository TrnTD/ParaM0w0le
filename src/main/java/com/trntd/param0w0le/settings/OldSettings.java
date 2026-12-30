package com.trntd.param0w0le.settings;

/** Cai dat ban truoc de lai trong Preferences, chung cho moi project. Khong bao gio tu ap dung. */
public final class OldSettings {

    private final SettingsStore store;
    private final Slot slot;
    private String text;

    OldSettings(SettingsStore store, Slot slot) {
        this.store = store;
        this.slot = slot;
        String saved = slot.get();
        // ban cu ma toan mac dinh thi khong co gi de hoi
        SettingsImport in = saved == null ? null : SettingsImport.read(new SettingsStore(), saved);
        this.text = in == null || in.json() == null || in.changes().isEmpty() ? null : saved;
    }

    /** Nhung gi se doi neu dung lai cai dat cu. Null neu khong co, hoac dang dung dung nhu vay roi. */
    public SettingsImport offer() {
        if (text == null) return null;
        SettingsImport in = SettingsImport.read(store, text);
        return in.changes().isEmpty() ? null : in;
    }

    /** Xoa han khoi Burp. Tra ve viec hoan tac. */
    public Runnable delete() {
        String was = text;
        slot.set(null);
        text = null;
        return () -> {
            slot.set(was);
            text = was;
        };
    }
}
