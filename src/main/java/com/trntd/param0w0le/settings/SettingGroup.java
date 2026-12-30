package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ScanKind;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Nhom cai dat. kinds rong nghia la dung chung cho ca extension, khong rieng scan nao. note: cau giai thich chung duoi ten nhom. */
public record SettingGroup(String name, Set<ScanKind> kinds, List<Setting> settings, String note) {

    public static SettingGroup of(String name, Set<ScanKind> kinds, Setting... settings) {
        return new SettingGroup(name, kinds, Arrays.asList(settings), "");
    }

    public SettingGroup note(String text) { return new SettingGroup(name, kinds, settings, text); }

    /** Scan nay co dung muc cai dat nay khong. */
    public boolean usedBy(Setting s, ScanKind kind) {
        return s.onlyFor().isEmpty() ? kinds.contains(kind) : s.onlyFor().contains(kind);
    }
}
