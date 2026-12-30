package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ket qua cua tung API, xep mot lan cho moi nhip ve. Cai bi danh dau bao nham de rieng, khong dem.
 * Lay tu kho ket qua chu khong tu ScanJob, vi nguoi dung co the da xoa bot.
 */
public final class Found {

    private final Map<Integer, List<Finding>> by = new HashMap<>();
    private final Map<Integer, List<Finding>> wrong = new HashMap<>();

    public Found(Collection<Finding> all) {
        for (Finding f : all) (f.falsePositive() ? wrong : by).computeIfAbsent(f.apiId(), k -> new ArrayList<>()).add(f);
        by.values().forEach(l -> l.sort(Finding.ORDER));
        wrong.values().forEach(l -> l.sort(Finding.ORDER));
    }

    /** Nang nhat len dau. */
    public List<Finding> list(ApiEntry a) { return by.getOrDefault(a.id(), List.of()); }

    /** Nhung cai nguoi dung danh dau la bao nham. */
    public List<Finding> wrong(ApiEntry a) { return wrong.getOrDefault(a.id(), List.of()); }

    public List<Finding> list(Collection<ApiEntry> apis) { return apis.stream().flatMap(a -> list(a).stream()).sorted(Finding.ORDER).toList(); }

    /** So ket qua cua tung muc, nang nhat truoc. Muc khong co ket qua nao thi khong co mat. */
    public Map<Severity, Integer> levels(Collection<ApiEntry> apis) {
        Map<Severity, Integer> n = new EnumMap<>(Severity.class);
        for (ApiEntry a : apis) for (Finding f : list(a)) n.merge(f.severity(), 1, Integer::sum);
        return n;
    }

    public int of(ApiEntry a) { return list(a).size(); }

    public int of(ApiEntry a, ScanKind k) { return (int) list(a).stream().filter(f -> f.kind() == k).count(); }
}
