package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ScanKind;

import java.util.EnumSet;
import java.util.Set;

/**
 * Mot muc cai dat. key la ten goc trong Param Miner, value la Boolean, Integer hoac String.
 * original: mac dinh cua Param Miner khi khac voi minh. onlyFor: chi nhung scan nay dung.
 * chip: ten ngan khi muc nay la mot nut trong mot hang nut, rong thi la mot dong rieng.
 */
public record Setting(String key, String label, Object value, String help,
                      Object original, String why, boolean added, int min, int max, Set<ScanKind> onlyFor, String chip) {

    public static Setting of(String key, String label, Object value, String help) {
        return new Setting(key, label, value, help, null, "", false, Integer.MIN_VALUE, Integer.MAX_VALUE, Set.of(), "");
    }

    public Setting range(int lo, int hi) {
        return new Setting(key, label, value, help, original, why, added, lo, hi, onlyFor, chip);
    }

    /** Muc nay khong co trong Param Miner. */
    public Setting isNew() {
        return new Setting(key, label, value, help, original, why, true, min, max, onlyFor, chip);
    }

    public Setting was(Object before, String reason) {
        return new Setting(key, label, value, help, before, reason, added, min, max, onlyFor, chip);
    }

    public Setting only(ScanKind first, ScanKind... rest) {
        return new Setting(key, label, value, help, original, why, added, min, max, EnumSet.of(first, rest), chip);
    }

    public Setting chip(String name) {
        return new Setting(key, label, value, help, original, why, added, min, max, onlyFor, name);
    }

    /** Dua gia tri nhap vao ve dung kieu va dung khoang cho phep. */
    public Object clean(Object input) {
        if (value instanceof Boolean) {
            return input instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(input));
        }
        if (value instanceof Integer) {
            try {
                long n = Math.round(Double.parseDouble(String.valueOf(input).trim()));
                return (int) Math.max(min, Math.min(max, n));
            } catch (NumberFormatException e) {
                return value;
            }
        }
        return input == null ? "" : String.valueOf(input);
    }
}
