package com.trntd.param0w0le.save;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Giu danh sach API va ket qua trong file project cua Burp, vai giay luu mot lan va chi ghi phan da doi.
 * Khoa co dang "api.12", "api.12.base", "find.3", "find.3.normal", "find.3.proof0".
 */
public final class ProjectSave {

    private static final int EVERY_SECONDS = 5;
    private static final String API = "api.";
    private static final String FIND = "find.";
    private static final String GROUPS = "groups";

    private final ScanEngine engine;
    private final SettingsStore settings;
    private final Vault vault;
    private final EventLog log;
    /** Nhung gi dang nam trong file, de khong ghi lai thu khong doi. */
    private final Map<String, Object> saved = new HashMap<>();
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ParaM0w0le save");
        t.setDaemon(true);
        return t;
    });
    private boolean complained;

    public ProjectSave(ScanEngine engine, SettingsStore settings, Vault vault, EventLog log) {
        this.engine = engine;
        this.settings = settings;
        this.vault = vault;
        this.log = log;
    }

    public void start() { worker.scheduleWithFixedDelay(this::save, EVERY_SECONDS, EVERY_SECONDS, TimeUnit.SECONDS); }

    /** Luu lan cuoi roi dung. */
    public void close() {
        worker.shutdown();
        save();
    }

    /** Doc lai nhung gi lan truoc da luu. Mot muc hong khong lam mat cac muc khac. */
    public synchronized void load() {
        Set<String> keys = vault.keys().stream().filter(ProjectSave::ours).collect(Collectors.toSet());
        List<ApiEntry> apis = new ArrayList<>();
        Map<Integer, String> sameKeys = new HashMap<>();
        List<Finding> finds = new ArrayList<>();
        int bad = 0;
        for (int id : ids(keys, API)) {
            try {
                Fields f = Fields.read(vault.text(API + id));
                Exchange base = vault.exchange(API + id + ".base");
                if (base == null) throw new IllegalArgumentException("No request");
                apis.add(ApiCodec.read(id, f, base));
                sameKeys.put(id, ApiCodec.sameKey(f));
            } catch (RuntimeException e) {
                bad++;
            }
        }
        Map<Integer, ApiEntry> byId = new HashMap<>();
        apis.forEach(a -> byId.put(a.id(), a));
        for (int id : ids(keys, FIND)) {
            try {
                Finding f = FindingCodec.read(id, Fields.read(vault.text(FIND + id)), byId::get, part -> vault.exchange(FIND + id + "." + part));
                if (f != null) finds.add(f);
            } catch (RuntimeException e) {
                bad++;
            }
        }
        for (String k : keys) saved.put(k, "");
        for (ApiEntry a : apis) saved.put(API + a.id() + ".base", a.base());
        for (Finding f : finds) parts(f).keySet().forEach(k -> saved.put(k, "written"));
        if (!apis.isEmpty()) {
            engine.load(apis, sameKeys, finds);
            log.info("Loaded " + Text.plural(apis.size(), "API") + " and " + Text.plural(finds.size(), "find") + " saved in this project");
        }
        // nhom trong van duoc luu, nen doc ca khi chua co API nao
        try {
            if (keys.contains(GROUPS)) engine.groups().load(GroupCodec.read(vault.text(GROUPS), byId.keySet()));
        } catch (RuntimeException e) {
            bad++;
        }
        if (bad > 0) log.warn("Couldn't read " + Text.plural(bad, "saved item") + " in this project");
    }

    /** Trong file project con co cai dat, noi khac lo. Khong dung vao khoa cua noi khac, khong thi luc don se xoa mat. */
    private static boolean ours(String key) { return key.startsWith(API) || key.startsWith(FIND) || key.equals(GROUPS); }

    private static List<Integer> ids(Set<String> keys, String prefix) {
        return keys.stream().filter(k -> k.matches(java.util.regex.Pattern.quote(prefix) + "\\d{1,9}")).map(k -> Integer.valueOf(k.substring(prefix.length()))).sorted().toList();
    }

    public synchronized void save() {
        try {
            write();
            complained = false;
        } catch (RuntimeException e) {
            // luu lai sau vai giay nua, chi bao mot lan
            if (!complained) log.error("Couldn't save to the Burp project: " + e.getMessage());
            complained = true;
        }
    }

    private void write() {
        Set<String> keep = new HashSet<>();
        if (settings.on("save in project")) {
            for (ApiEntry a : engine.apis()) {
                String key = API + a.id();
                // ban tin truoc, chu sau: neu dung giua chung thi khong co muc nao tro toi ban tin chua ghi
                Exchange base = a.base();
                if (saved.get(key + ".base") != base) {
                    vault.exchange(key + ".base", base);
                    saved.put(key + ".base", base);
                }
                text(key, ApiCodec.write(a, engine.sameKey(a)));
                keep.add(key);
                keep.add(key + ".base");
            }
            if (!engine.groups().all().isEmpty()) {
                text(GROUPS, GroupCodec.write(engine.groups()));
                keep.add(GROUPS);
            }
            for (Finding f : engine.findings().all()) {
                Map<String, Exchange> parts = parts(f);
                parts.forEach((k, e) -> {
                    if (saved.get(k) == null) vault.exchange(k, e);
                    saved.put(k, "written");
                });
                text(FIND + f.id(), FindingCodec.write(f));
                keep.addAll(parts.keySet());
                keep.add(FIND + f.id());
            }
        }
        for (String k : List.copyOf(saved.keySet())) {
            if (keep.contains(k)) continue;
            vault.delete(k);
            saved.remove(k);
        }
    }

    private void text(String key, String now) {
        if (now.equals(saved.get(key))) return;
        vault.text(key, now);
        saved.put(key, now);
    }

    private static Map<String, Exchange> parts(Finding f) {
        Map<String, Exchange> out = new HashMap<>();
        if (f.normal() != null) out.put(FIND + f.id() + "." + FindingCodec.NORMAL, f.normal());
        for (int i = 0; i < f.evidence().size(); i++) out.put(FIND + f.id() + "." + FindingCodec.proof(i), f.evidence().get(i).exchange());
        return out;
    }
}
