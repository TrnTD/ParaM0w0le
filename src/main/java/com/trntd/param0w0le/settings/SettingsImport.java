package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.util.Json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Doc file cai dat truoc khi ap dung. changes: nhung gi se doi. skipped: nhung gi trong file khong dung duoc.
 * json: ban sach de dua vao kho, null neu file khong phai file cai dat.
 */
public record SettingsImport(String json, List<String> changes, List<String> skipped) {

    private static final String APP = "app";
    private static final String NAME = "ParaM0w0le settings";
    private static final String SHARED = "shared";

    public static String write(SettingsStore store) { return write(store.toJson()); }

    /** json lay tu SettingsStore.toJson(). Moi muc mot dong, theo thu tu trong danh muc, de con sua tay duoc. */
    static String write(String json) {
        Map<String, String> parts = new LinkedHashMap<>();
        parts.put(APP, Json.write(Json.text(NAME)));
        if (Json.parse(json) instanceof Json.Obj root) root.map().forEach((name, n) -> parts.put(name, n instanceof Json.Obj o ? lines(o) : Json.write(n)));
        return "{\n" + join(parts, "  ") + "\n}\n";
    }

    private static String lines(Json.Obj values) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Setting s : SettingsCatalog.all()) if (values.map().containsKey(s.key())) out.put(s.key(), Json.write(values.map().get(s.key())));
        return out.isEmpty() ? "{}" : "{\n" + join(out, "    ") + "\n  }";
    }

    private static String join(Map<String, String> parts, String before) {
        return parts.entrySet().stream().map(e -> before + Json.write(Json.text(e.getKey())) + ": " + e.getValue()).collect(Collectors.joining(",\n"));
    }

    /** File giong het cai dat dang dung, khong co gi de hoi nguoi dung. */
    public boolean same() { return json != null && changes.isEmpty() && skipped.isEmpty(); }

    public static SettingsImport read(SettingsStore now, String text) {
        // Notepad hay them dau BOM vao dau file
        String t = text.startsWith("\ufeff") ? text.substring(1) : text;
        if (!(Json.parse(t) instanceof Json.Obj root) || !(root.map().get(SHARED) instanceof Json.Obj)) return new SettingsImport(null, List.of(), List.of());
        List<String> skipped = new ArrayList<>();
        SettingsStore next = new SettingsStore();
        // gia tri dung chung phai vao truoc, vi gia tri rieng trung voi no thi khong can giu
        take(next, null, SHARED, root.map().get(SHARED), skipped);
        root.map().forEach((name, n) -> {
            if (name.equals(APP) || name.equals(SHARED)) return;
            if (name.equals(SettingsStore.USUAL)) {
                if (n instanceof Json.Str s) next.usualScans(SettingsStore.kinds(s.value())); else skipped.add(name + ": not a list of scans");
                return;
            }
            ScanKind k = ScanKind.byId(name);
            if (k == null) skipped.add(name + ": there is no such scan"); else take(next, k, k.label, n, skipped);
        });
        return new SettingsImport(next.toJson(), changes(now, next), skipped);
    }

    private static void take(SettingsStore next, ScanKind kind, String where, Json.Node n, List<String> skipped) {
        if (!(n instanceof Json.Obj o)) {
            skipped.add(where + ": not a list of settings");
            return;
        }
        o.map().forEach((key, v) -> {
            String text = v instanceof Json.Str s ? s.value() : v instanceof Json.Lit l ? l.raw() : null;
            if (!SettingsCatalog.has(key)) {
                skipped.add(key + ": there is no such setting");
                return;
            }
            Setting s = SettingsCatalog.get(key);
            String problem = text == null ? "This value can't be read." : SettingInput.problem(s, text);
            if (problem.isEmpty()) next.set(kind, key, SettingInput.clean(s, text)); else skipped.add(s.label() + ": " + problem);
        });
    }

    private static List<String> changes(SettingsStore now, SettingsStore next) {
        List<String> out = new ArrayList<>();
        for (Setting s : SettingsCatalog.all()) {
            Object a = now.value(s.key());
            Object b = next.value(s.key());
            if (!a.equals(b)) out.add(s.label() + ": " + SettingInput.plain(a) + " → " + SettingInput.plain(b));
        }
        for (ScanKind k : ScanKind.values()) {
            for (Setting s : SettingsCatalog.all()) {
                String a = own(now, k, s);
                String b = own(next, k, s);
                if (!a.equals(b)) out.add(s.label() + ", only for " + k.label + ": " + a + " → " + b);
            }
        }
        return out;
    }

    private static String own(SettingsStore store, ScanKind k, Setting s) {
        return store.isChanged(k, s.key()) ? SettingInput.plain(store.value(k, s.key())) : "shared value";
    }
}
