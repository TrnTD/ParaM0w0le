package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Text;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Gom moi ten can thu cho mot lan scan, bo trung. Ten lay tu chinh target dung dau vi de trung nhat
 * (Param Miner dinh lam vay nhung lai xep chung xuong cuoi).
 */
final class WordSource {

    static final String YOURS = "Added by you";

    private final ApiEntry api;
    private final Options o;
    private final Memory memory;
    private final InputType type;
    private final Consumer<String> warn;
    private final Function<Req, Resp> fetch;
    private int bruteSeed;

    WordSource(ScanContext c, InputType type) { this(c.api(), c.options(), c.memory(), type, c::warn, r -> c.sendFresh(r).resp()); }

    /** fetch = null: chi xem truoc danh sach, khong gui gi. */
    WordSource(ApiEntry api, Options o, Memory memory, InputType type, Consumer<String> warn, Function<Req, Resp> fetch) {
        this.api = api;
        this.o = o;
        this.memory = memory;
        this.type = type;
        this.warn = warn;
        this.fetch = fetch;
    }

    /** Moi API giu mot ban danh sach, dung chung chuoi de do ton bo nho. */
    List<String> all() { return new ArrayList<>(sources().keySet().stream().map(String::intern).toList()); }

    /** Moi ten kem noi lay ra no, theo thu tu se thu. */
    Map<String, String> sources() {
        Map<String, String> out = new LinkedHashMap<>();
        put(out, YOURS, OwnNames.added(o));
        put(out, "This API", fromTarget());
        put(out, "Your browsing", memory.learned());
        if (o.on("use custom wordlist")) put(out, "Your own wordlist", custom());
        if (o.on("use basic wordlist")) put(out, "Core wordlist", Wordlists.builtIn(type == InputType.HEADER ? Wordlists.HEADERS : Wordlists.PARAMS));
        if (o.on("use assetnote params")) put(out, "Assetnote wordlist", Wordlists.builtIn(Wordlists.ASSETNOTE));
        if (o.on("use bonus wordlist")) {
            for (String list : List.of(Wordlists.FUNCTIONS, type == InputType.HEADER ? Wordlists.PARAMS : Wordlists.HEADERS, Wordlists.WORDS)) {
                put(out, "General wordlist", Wordlists.builtIn(list));
            }
        }
        return out;
    }

    /** Ten tu them ma danh sach khac cung co thi ghi ten danh sach do, vi bo phan tu them di no van con. */
    private void put(Map<String, String> out, String from, Collection<String> names) {
        for (String n : prepare(names)) out.merge(n, from, (was, now) -> was.equals(YOURS) ? now : was);
    }

    private List<String> custom() {
        String path = o.text("custom wordlist path");
        if (path.isBlank()) {
            warn.accept("Your own wordlist is on but no path is set");
            return List.of();
        }
        try {
            return Wordlists.file(path);
        } catch (IOException | RuntimeException e) {
            warn.accept("Can't read the wordlist " + path);
            return List.of();
        }
    }

    private Set<String> fromTarget() {
        Set<String> out = new LinkedHashSet<>();
        Map<String, String> known = new HashMap<>();
        for (String n : KeyExtractor.names(api.req(), type == InputType.HEADER ? InputType.QUERY : type)) {
            known.putIfAbsent(KeyPath.last(n), KeyPath.parent(n));
        }
        if (o.on("response-body")) {
            addKeys(api.resp(), known, out);
            // cung duong dan voi GET hay lo ra ten truong ma POST, PUT nhan
            if (fetch != null && !api.req().method().equals("GET")) {
                addKeys(fetch.apply(api.req().withMethod("GET").withoutHeader("Content-Length")
                        .withoutHeader("Content-Type").withBodyKeepingLength("")), known, out);
            }
        }
        if (o.on("response-headers")) out.addAll(KeyExtractor.words(api.resp().head()));
        if (o.on("response-body")) out.addAll(KeyExtractor.words(api.resp().body()));
        if (o.on("request")) out.addAll(KeyExtractor.words(api.req().text()));
        return out;
    }

    private void addKeys(Resp r, Map<String, String> known, Set<String> out) {
        for (String k : KeyExtractor.fromResponse(r, known)) out.add(k);
    }

    /** Lam sach mot danh sach cho hop voi noi se gui. */
    List<String> prepare(Collection<String> names) {
        int max = o.number("max param length");
        List<String> out = new ArrayList<>(names.size());
        for (String raw : names) {
            // dau | va xuong dong khong the nam trong ten
            if (raw.isBlank() || raw.indexOf('|') >= 0) continue;
            String value = raw.contains("~") ? raw.substring(raw.indexOf('~')) : "";
            String name = Marker.nameOf(raw);
            if (type == InputType.HEADER) {
                name = KeyPath.last(name).replaceAll("[^a-zA-Z0-9_-]", "").replaceFirst("^[_-]+", "").toLowerCase(Locale.ROOT);
            } else if (type == InputType.XML) {
                // ten the phai bat dau bang chu
                name = KeyPath.last(name).replaceAll("[^a-zA-Z0-9_.-]", "").replaceFirst("^[0-9.-]+", "");
            } else if (type != InputType.JSON) {
                name = name.startsWith("[") ? KeyPath.last(name) : name;
            }
            name = Text.cut(name, max);
            if (!name.isEmpty() && !(type != InputType.JSON && KeyPath.index(name) >= 0)) out.add(name + value);
        }
        return type == InputType.HEADER ? HeaderVariants.expand(out, o) : out;
    }

    /** Sinh them ten khi da het danh sach: a, b, ..., z, 1a, ... */
    List<String> brute(int count) {
        List<String> out = new ArrayList<>(count);
        while (out.size() < count) {
            String w = Integer.toString(++bruteSeed, 36);
            if (w.indexOf('0') < 0 && !Character.isDigit(w.charAt(0))) out.add(w);
        }
        return out;
    }
}
