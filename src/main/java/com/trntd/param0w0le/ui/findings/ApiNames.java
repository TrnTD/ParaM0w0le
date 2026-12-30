package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Ten API trong danh sach "Found on". Hai API cung method, cung duong dan tren cung host thi noi them cho khac nhau, khong thi nhin y het. */
final class ApiNames {

    private static final List<Function<ApiEntry, String>> CLUES = List.of(
            a -> a.req().query().isEmpty() ? "" : "?" + a.req().query(),
            a -> ", port " + a.req().service().port(),
            a -> a.resp().ok() ? ", status " + a.resp().status() : ", no response");

    private ApiNames() { }

    /** Ten theo id cua ket qua. */
    static Map<Integer, String> of(Collection<Finding> finds, Collection<ApiEntry> apis) {
        Map<Integer, ApiEntry> byId = new HashMap<>();
        for (ApiEntry a : apis) byId.put(a.id(), a);
        Map<String, ArrayList<Finding>> twins = new LinkedHashMap<>();
        for (Finding f : finds) twins.computeIfAbsent(f.host() + "|" + f.api(), k -> new ArrayList<>()).add(f);
        Map<Integer, String> names = new HashMap<>();
        for (List<Finding> same : twins.values()) {
            for (Finding f : same) names.put(f.id(), f.api());
            if (same.size() < 2) continue;
            for (Function<ApiEntry, String> clue : CLUES) {
                Function<Finding, String> say = f -> byId.containsKey(f.apiId()) ? clue.apply(byId.get(f.apiId())) : "";
                if (same.stream().map(say).distinct().count() > 1) for (Finding f : same) names.merge(f.id(), say.apply(f), String::concat);
            }
            // giong nhau hoan toan thi danh so
            Map<String, Integer> seen = new HashMap<>();
            for (Finding f : same) {
                int n = seen.merge(names.get(f.id()), 1, Integer::sum);
                if (n > 1) names.merge(f.id(), " (" + n + ")", String::concat);
            }
        }
        return names;
    }
}
