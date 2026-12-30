package com.trntd.param0w0le.settings.catalog;

import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gom moi muc cai dat lai mot cho. */
public final class SettingsCatalog {

    private static final List<SettingGroup> GROUPS;
    private static final Map<String, Setting> BY_KEY = new LinkedHashMap<>();

    static {
        List<SettingGroup> all = new ArrayList<>();
        all.addAll(GeneralSettings.groups());
        all.addAll(GuessSettings.groups());
        all.addAll(CheckSettings.groups());
        all.addAll(TrafficSettings.groups());
        GROUPS = List.copyOf(all);
        for (SettingGroup g : GROUPS) {
            for (Setting s : g.settings()) {
                if (BY_KEY.put(s.key(), s) != null) throw new IllegalStateException("Duplicate setting: " + s.key());
            }
        }
    }

    private SettingsCatalog() { }

    /** Muc co tinh bo, kem ly do, de hien trong tab Settings. */
    public static final Map<String, String> LEFT_OUT = new LinkedHashMap<>();

    static {
        LEFT_OUT.put("max one per host", "Would stop after one API, and Param Miner no longer uses it.");
        LEFT_OUT.put("max one per host+status", "Same reason.");
        LEFT_OUT.put("rotation interval", "Param Miner's own help says it doesn't work.");
        LEFT_OUT.put("rotation increment", "Param Miner's own help says it doesn't work.");
        LEFT_OUT.put("I read the docs", "Only hid a reminder message.");
    }

    public static List<SettingGroup> groups() { return GROUPS; }

    public static Setting get(String key) {
        Setting s = BY_KEY.get(key);
        if (s == null) throw new IllegalArgumentException("Unknown setting: " + key);
        return s;
    }

    public static boolean has(String key) { return BY_KEY.containsKey(key); }

    public static Iterable<Setting> all() { return BY_KEY.values(); }
}
