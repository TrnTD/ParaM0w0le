package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.util.Json;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phim nao dang khong dung duoc, va viec nho phim cho moi project.
 * Phim bi extension khac giu thi project nao cung bi, nen khong bat nguoi dung doi lai o tung project.
 */
public final class HotkeyState {

    private final Map<String, String> problems = new ConcurrentHashMap<>();
    private String saved = "{}";

    /** Vi sao phim cua muc nay khong an, rong neu an hoac khong phai phim tat. */
    public String problem(String key) { return problems.getOrDefault(key, ""); }

    public void problem(Hotkey h, String why) { if (why.isEmpty()) problems.remove(h.key); else problems.put(h.key, why); }

    /** Lay phim da chon lan truoc, roi tu do ghi lai moi khi doi. Goi sau khi da doc cai dat cua project. */
    public void remember(SettingsStore store, Slot everywhere) {
        String text = everywhere.get();
        if (text != null && Json.parse(text) instanceof Json.Obj o) {
            for (Hotkey h : Hotkey.values()) {
                Object keys = o.map().get(h.key) instanceof Json.Str s ? s.value() : SettingsCatalog.get(h.key).value();
                if (!keys.equals(store.value(h.key))) store.set(null, h.key, keys);
            }
        }
        saved = json(store);
        store.onChange(() -> save(store, everywhere));
    }

    private synchronized void save(SettingsStore store, Slot everywhere) {
        String now = json(store);
        if (now.equals(saved)) return;
        everywhere.set(now);
        saved = now;
    }

    /** Chi nhung phim khac mac dinh. */
    private static String json(SettingsStore store) {
        Map<String, Json.Node> out = new LinkedHashMap<>();
        for (Hotkey h : Hotkey.values()) if (store.isChanged(null, h.key)) out.put(h.key, Json.text(store.text(h.key)));
        return Json.write(new Json.Obj(out));
    }
}
