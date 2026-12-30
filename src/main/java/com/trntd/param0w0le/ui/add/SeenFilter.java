package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.BurpActions.Seen;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Loc danh sach lay tu site map. Rong o moi muc nghia la khong loc theo muc do. */
record SeenFilter(String host, String method, String text, boolean files, boolean known, boolean scope, SeenOrder order) {

    private static final String STATIC = "(?i).*\\.(js|css|map|png|jpe?g|gif|svg|ico|webp|avif|woff2?|ttf|eot|otf|mp[34]|webm|pdf|zip|wasm)";

    static String key(Seen s) { return s.method() + " " + s.origin() + s.path(); }

    /** Site map co the co nhieu dong cho cung mot dia chi, chi can mot. */
    static List<Seen> unique(List<Seen> raw) {
        Map<String, Seen> out = new LinkedHashMap<>();
        for (Seen s : raw) out.putIfAbsent(key(s), s);
        return List.copyOf(out.values());
    }

    /** Khoa cua cac API da co trong danh sach scan. */
    static Set<String> have(List<ApiEntry> apis) {
        Set<String> out = new HashSet<>();
        for (ApiEntry a : apis) out.add(a.req().method() + " " + a.req().service().origin() + a.req().path());
        return out;
    }

    static boolean isFile(Seen s) { return s.path().matches(STATIC); }

    List<Seen> apply(List<Seen> all, Set<String> have) {
        Stream<Seen> s = all.stream().filter(x -> host.isEmpty() || x.origin().equals(host))
                .filter(x -> method.isEmpty() || x.method().equalsIgnoreCase(method))
                .filter(x -> files || !isFile(x))
                .filter(x -> !scope || x.inScope())
                .filter(x -> known || !have.contains(key(x)))
                .filter(x -> text.isEmpty() || key(x).toLowerCase().contains(text) || (x.method() + " " + x.path()).toLowerCase().contains(text));
        return (order.by == null ? s : s.sorted(order.by)).toList();
    }
}
