package com.trntd.param0w0le.diff;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dau van tay tho cua response: ma trang thai, ten header, tieu de trang, noi chuyen huong. */
public final class Fingerprint {

    public static final String STATUS = "status code";
    public static final String HEADERS = "header names";
    public static final String TITLE = "page title";
    public static final String LOCATION = "redirect target";

    private static final Pattern TITLE_TAG = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private Map<String, Object> steady;

    public Fingerprint() { }

    public Fingerprint(Exchange e) { add(e); }

    public Fingerprint add(Exchange e) {
        Map<String, Object> m = read(e);
        if (steady == null) {
            steady = m;
        } else {
            steady.entrySet().removeIf(x -> !x.getValue().equals(m.get(x.getKey())));
        }
        return this;
    }

    /** Khong con gi on dinh de so sanh. */
    public boolean useless() { return steady == null || steady.isEmpty(); }

    public boolean matches(Exchange e) { return differences(e).isEmpty(); }

    public List<String> differences(Exchange e) {
        Map<String, Object> m = read(e);
        List<String> out = new ArrayList<>();
        steady.forEach((k, v) -> { if (!v.equals(m.get(k))) out.add(k); });
        return out;
    }

    private static Map<String, Object> read(Exchange e) {
        Map<String, Object> m = new LinkedHashMap<>();
        Resp r = e.resp();
        m.put(STATUS, r.status());
        if (!r.ok()) return m;
        m.put(HEADERS, r.headerNames().stream().map(String::toLowerCase).sorted().toList());
        m.put(TITLE, title(r));
        String to = r.header("Location");
        String host = e.req().header("Host");
        // bo ten mien da gui de hai host khac nhau cung chuyen ve chinh no khong bi coi la khac
        m.put(LOCATION, to == null ? "" : to.split("\\?")[0].replaceFirst("^https?://" + Pattern.quote(host == null ? "" : host), ""));
        return m;
    }

    public static String title(Resp r) {
        Matcher m = TITLE_TAG.matcher(r.body());
        return m.find() ? m.group(1).strip() : "";
    }
}
