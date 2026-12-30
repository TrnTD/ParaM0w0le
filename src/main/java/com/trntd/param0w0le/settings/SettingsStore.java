package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.util.Json;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Giu gia tri dung chung va gia tri mac dinh cua tung scan. Chi luu nhung gi khac mac dinh.
 * Gia tri rieng cua mot API nam trong chinh API do, o day chi biet cach tra: API, roi scan, roi dung chung.
 */
public final class SettingsStore implements Options {

    static final String USUAL = "usual scans";

    private final Map<String, Object> shared = new ConcurrentHashMap<>();
    private final Map<ScanKind, Map<String, Object>> own = new EnumMap<>(ScanKind.class);
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private final List<Runnable> apiListeners = new CopyOnWriteArrayList<>();
    /** Scan tick san cho API moi, theo thu tu chay. Cung la bo scan cua "Run the usual scans". */
    private volatile List<ScanKind> usual = ScanKind.DEFAULTS;
    private final HotkeyState hotkeys = new HotkeyState();
    private SettingsHome home;

    public SettingsStore() {
        for (ScanKind k : ScanKind.values()) own.put(k, new ConcurrentHashMap<>());
    }

    @Override
    public Object value(String key) {
        Object v = shared.get(key);
        return v == null ? SettingsCatalog.get(key).value() : v;
    }

    public Object value(ScanKind kind, String key) {
        Object v = kind == null ? null : own.get(kind).get(key);
        return v == null ? value(key) : v;
    }

    /** Cai dat nhin tu mot scan: gia tri rieng truoc, khong co thi lay gia tri dung chung. */
    public Options forKind(ScanKind kind) { return key -> value(kind, key); }

    public Object value(ApiEntry api, ScanKind kind, String key) {
        Object v = api.own().get(kind, key);
        return v == null ? value(kind, key) : v;
    }

    /** Cai dat nhin tu mot scan tren mot API: gia tri rieng cua API do dung truoc het. */
    public Options forApi(ApiEntry api, ScanKind kind) { return key -> value(api, kind, key); }

    /** Doi gia tri chi cho cac API nay. Bang gia tri mac dinh thi khong con la gia tri rieng nua. */
    public void set(Collection<ApiEntry> on, ScanKind kind, String key, Object input) {
        Object v = SettingsCatalog.get(key).clean(input);
        for (ApiEntry a : on) if (v.equals(value(kind, key))) a.own().remove(kind, key); else a.own().put(kind, key, v);
        ownChanged();
    }

    public void reset(Collection<ApiEntry> on, ScanKind kind, String key) {
        on.forEach(a -> a.own().remove(kind, key));
        ownChanged();
    }

    /** Goi sau khi doi gia tri rieng cua API ma khong qua day, vi du luc hoan tac. */
    public void ownChanged() { apiListeners.forEach(Runnable::run); }

    /** kind = null: doi gia tri dung chung. */
    public void set(ScanKind kind, String key, Object input) {
        Setting s = SettingsCatalog.get(key);
        Object v = s.clean(input);
        if (kind == null) {
            if (v.equals(s.value())) shared.remove(key); else shared.put(key, v);
        } else if (v.equals(value(key))) {
            own.get(kind).remove(key);
        } else {
            own.get(kind).put(key, v);
        }
        changed();
    }

    public void reset(ScanKind kind, String key) {
        if (kind == null) shared.remove(key); else own.get(kind).remove(key);
        changed();
    }

    public List<ScanKind> usualScans() { return usual; }

    public void usualScans(List<ScanKind> kinds) {
        usual = List.copyOf(kinds);
        changed();
    }

    /** Khac mac dinh (kind = null) hoac co gia tri rieng cho scan nay. */
    public boolean isChanged(ScanKind kind, String key) {
        return kind == null ? shared.containsKey(key) : own.get(kind).containsKey(key);
    }

    public int ownCount(ScanKind kind) { return own.get(kind).size(); }

    /** So muc dung chung dang khac mac dinh. */
    public int sharedCount() { return shared.size(); }

    public void onChange(Runnable r) { listeners.add(r); }

    /** Ca khi chi doi gia tri rieng cua mot API. */
    public void onAnyChange(Runnable r) {
        listeners.add(r);
        apiListeners.add(r);
    }

    private void changed() { listeners.forEach(Runnable::run); }

    /** Noi luu bo cai dat nay. Khong co Burp thi chi giu trong bo nho. */
    public synchronized SettingsHome home() {
        if (home == null) home = new SettingsHome(this, Slot.memory(), Slot.memory(), Slot.memory(), new EventLog());
        return home;
    }

    public synchronized void home(SettingsHome h) { home = h; }

    public HotkeyState hotkeys() { return hotkeys; }

    public String toJson() {
        Map<String, Json.Node> root = new LinkedHashMap<>();
        root.put("shared", node(shared));
        own.forEach((k, m) -> { if (!m.isEmpty()) root.put(k.id, node(m)); });
        if (!usual.equals(ScanKind.DEFAULTS)) root.put(USUAL, Json.text(usual.stream().map(k -> k.id).collect(Collectors.joining(","))));
        return Json.write(new Json.Obj(root));
    }

    private static Json.Obj node(Map<String, Object> m) {
        Map<String, Json.Node> out = new LinkedHashMap<>();
        m.forEach((k, v) -> out.put(k, Json.text(String.valueOf(v))));
        return new Json.Obj(out);
    }

    /** Nap ban luu, giu nhung muc ban luu khong nhac toi. Muc la hoac ban luu hong thi bo qua. */
    public void load(String json) { read(json, false); }

    /** Lam cho moi gia tri giong het ban luu, muc khong co trong do ve mac dinh. Dung cho nhap file va hoan tac. */
    public void replaceWith(String json) { read(json, true); }

    private void read(String json, boolean exact) {
        if (json == null || !(Json.parse(json) instanceof Json.Obj root)) return;
        apply(shared, values(root.map().get("shared")), exact);
        shared.entrySet().removeIf(e -> e.getValue().equals(SettingsCatalog.get(e.getKey()).value()));
        for (ScanKind k : ScanKind.values()) apply(own.get(k), values(root.map().get(k.id)), exact);
        if (root.map().get(USUAL) instanceof Json.Str s) {
            usual = kinds(s.value());
        } else if (exact) {
            usual = ScanKind.DEFAULTS;
        }
        changed();
    }

    /** "header,query" thanh danh sach scan, ten la thi bo qua. */
    static List<ScanKind> kinds(String text) { return Arrays.stream(text.split(",")).map(ScanKind::byId).filter(Objects::nonNull).distinct().toList(); }

    /** Khong xoa het roi ghi lai, vi luong scan co the dang doc giua chung. */
    private static void apply(Map<String, Object> to, Map<String, Object> next, boolean exact) {
        if (exact) to.keySet().retainAll(next.keySet());
        to.putAll(next);
    }

    private static Map<String, Object> values(Json.Node n) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!(n instanceof Json.Obj o)) return out;
        o.map().forEach((key, v) -> {
            if (!SettingsCatalog.has(key)) return;
            // file sua tay co the viet so va true/false khong co nhay
            String text = v instanceof Json.Str t ? t.value() : v instanceof Json.Lit l ? l.raw() : null;
            if (text == null) return;
            out.put(key, SettingsCatalog.get(key).clean(text));
        });
        return out;
    }
}
