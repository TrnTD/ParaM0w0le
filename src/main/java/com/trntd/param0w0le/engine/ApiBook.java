package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Danh sach API: them, xoa, dua lai, nhan ra cai trung. Khong tu khoa, ScanEngine giu khoa khi goi. */
final class ApiBook {

    private final SettingsStore settings;
    private final FindingStore findings;
    private final List<ApiEntry> apis = new CopyOnWriteArrayList<>();
    private final Map<String, ApiEntry> keys = new HashMap<>();
    /** Khoa luc them vao. Khong tinh lai, vi khi do API co the chua co tra loi goc. */
    private final Map<Integer, String> keyOf = new HashMap<>();
    private int lastId;

    ApiBook(SettingsStore settings, FindingStore findings) {
        this.settings = settings;
        this.findings = findings;
    }

    List<ApiEntry> all() { return apis; }

    /** run = false: chi tick san, nguoi dung bam Start moi chay. */
    AddResult add(List<Exchange> requests, Collection<ScanKind> kinds, boolean run) {
        List<ApiEntry> added = new ArrayList<>();
        int same = 0;
        int filtered = 0;
        for (Exchange e : requests) {
            boolean bad = !ApiFilter.requestProblem(e.req(), settings).isEmpty()
                    || e.resp().ok() && !ApiFilter.responseProblem(e.resp(), settings).isEmpty();
            if (bad) {
                filtered++;
                continue;
            }
            String key = ApiFilter.key(e.req(), e.resp(), settings);
            if (keys.containsKey(key) && settings.on("use key")) {
                same++;
                continue;
            }
            ApiEntry api = new ApiEntry(++lastId, e);
            keys.put(key, api);
            keyOf.put(api.id(), key);
            for (ScanKind k : kinds) api.put(run ? new ScanJob(k) : ScanJob.ready(k));
            if (run && !kinds.isEmpty()) askFirst(api);
            apis.add(api);
            added.add(api);
        }
        return new AddResult(added, same, filtered);
    }

    /** DELETE co the xoa du lieu that, cho nguoi dung dong y mot lan roi moi chay. */
    static void askFirst(ApiEntry a) {
        if (a.req().method().equals("DELETE") && !a.allowed() && a.holdReason().isEmpty()) a.hold("DELETE can remove data. Press Resume to scan it anyway.");
    }

    ApiEntry similar(Exchange e) { return settings.on("use key") ? keys.get(ApiFilter.key(e.req(), e.resp(), settings)) : null; }

    String key(ApiEntry a) { return keyOf.get(a.id()); }

    void edit(ApiEntry api, Exchange to) {
        String key = ApiFilter.key(to.req(), to.resp(), settings);
        keys.values().remove(api);
        keys.putIfAbsent(key, api);
        keyOf.put(api.id(), key);
        api.edit(to);
    }

    Removed remove(Collection<ApiEntry> which) {
        List<ApiEntry> gone = apis.stream().filter(which::contains).toList();
        List<Finding> finds = findings.all().stream().filter(f -> gone.stream().anyMatch(a -> a.id() == f.apiId())).toList();
        Map<ApiEntry, List<ScanKind>> cut = new HashMap<>();
        for (ApiEntry a : gone) {
            cut.put(a, a.jobs().stream().filter(j -> j.state().busy()).map(ScanJob::kind).toList());
            a.all().filter(j -> j.state().busy()).toList().forEach(j -> {
                j.cancel();
                if (j.isCheck()) a.checked(j);
            });
            findings.removeApi(a.id());
        }
        apis.removeAll(gone);
        keys.values().removeAll(gone);
        return new Removed(gone, finds, cut);
    }

    void restore(Removed r) {
        List<ApiEntry> next = new ArrayList<>(apis);
        for (ApiEntry a : r.apis()) {
            if (next.contains(a)) continue;
            for (ScanKind k : r.cut().get(a)) a.put(new ScanJob(k));
            next.add(a);
            lastId = Math.max(lastId, a.id());
        }
        next.sort(Comparator.comparing(ApiEntry::id));
        apis.clear();
        apis.addAll(next);
        findings.restore(r.findings());
        for (ApiEntry a : r.apis()) keys.putIfAbsent(keyOf.get(a.id()), a);
    }

    void load(List<ApiEntry> saved, Map<Integer, String> sameKeys, List<Finding> finds) {
        apis.addAll(saved);
        for (ApiEntry a : saved) {
            lastId = Math.max(lastId, a.id());
            String key = sameKeys.get(a.id());
            keyOf.put(a.id(), key);
            keys.putIfAbsent(key, a);
        }
        findings.restore(finds);
    }
}
