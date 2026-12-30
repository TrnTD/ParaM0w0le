package com.trntd.param0w0le.diff;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.settings.Options;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Chan dung cua mot nhom response. Chi giu nhung dac diem khong doi trong ca nhom,
 * nen trang tu thay doi moi lan tai khong gay bao dong gia.
 */
public final class Profile {

    private Map<String, Object> steady = new LinkedHashMap<>();
    private Map<String, Object> last = Map.of();
    private Exchange first;
    private Exchange latest;
    private int size;

    public Profile() { }

    public static Profile of(Exchange e, Options o) {
        Profile p = new Profile();
        Map<String, Object> m = Traits.of(e.resp(), o.text("canary"));
        for (String key : o.text("quantitative diff keys").split(",")) {
            Double v = measure(e.resp(), key.trim());
            if (v != null) m.put(key.trim(), new Timing(o.number("quantile factor")).add(v));
        }
        p.steady = m;
        p.last = m;
        p.first = e;
        p.latest = e;
        p.size = 1;
        return p;
    }

    private static Double measure(Resp r, String key) {
        return switch (key) {
            case "time" -> r.millis();
            case "length" -> (double) r.body().length();
            default -> null;
        };
    }

    public Exchange first() { return first; }
    /** Request dau tien co duoc tra loi khong. */
    public boolean answered() { return first.resp().ok(); }
    public Exchange latest() { return latest; }
    public int size() { return size; }

    public Profile copy() { return new Profile().add(this); }

    public Profile add(Profile p) {
        if (first == null) {
            first = p.first;
            steady = new LinkedHashMap<>(p.steady);
        } else {
            Map<String, Object> both = new LinkedHashMap<>();
            steady.forEach((k, v) -> {
                Object w = p.steady.get(k);
                if (v instanceof Timing t && w instanceof Timing u) both.put(k, t.merge(u));
                else if (v.equals(w)) both.put(k, v);
            });
            steady = both;
        }
        last = p.last;
        latest = p.latest;
        size += p.size;
        return this;
    }

    private static boolean same(Object a, Object b) {
        return a instanceof Timing t && b instanceof Timing u ? t.overlaps(u) : a != null && a.equals(b);
    }

    /** Mau moi khop voi moi dac diem on dinh cua nhom nay. */
    public boolean accepts(Profile sample) {
        return steady.entrySet().stream().allMatch(e -> same(e.getValue(), sample.steady.get(e.getKey())));
    }

    public boolean identical(Profile o) {
        return steady.keySet().equals(o.steady.keySet()) && accepts(o);
    }

    /** Cac dac diem on dinh o ca hai nhom nhung khac nhau. */
    public Set<String> differences(Profile o) {
        Set<String> out = new HashSet<>();
        steady.forEach((k, v) -> {
            if (o.steady.containsKey(k) && !same(v, o.steady.get(k))) out.add(k);
        });
        return out;
    }

    public Object trait(String key) { return steady.get(key); }

    /** Khac nhau chi boi so do nhu thoi gian, khong khac noi dung. */
    static boolean onlyMeasured(Profile a, Profile b) {
        Set<String> keys = new HashSet<>(a.last.keySet());
        keys.addAll(b.last.keySet());
        for (String k : keys) {
            Object v = a.last.get(k);
            Object w = b.last.get(k);
            if (!same(v, w) && !(v instanceof Timing && w instanceof Timing)) return false;
        }
        return true;
    }

    /** Hai nhom khong tach duoc khoi nhau, ke ca sau khi xet mau moi nhat cua moi nhom. */
    static boolean blurred(Profile without, Profile with, Profile lastWithout, Profile lastWith) {
        for (Map.Entry<String, Object> e : without.steady.entrySet()) {
            Object other = with.steady.get(e.getKey());
            Object v = other == null ? lastWith.steady.get(e.getKey()) : other;
            if (!same(e.getValue(), v)) return false;
        }
        for (Map.Entry<String, Object> e : with.steady.entrySet()) {
            if (!without.steady.containsKey(e.getKey())
                    && !same(e.getValue(), lastWithout.steady.get(e.getKey()))) return false;
        }
        return true;
    }

    /** Cau ngan noi response thay doi the nao, cho nguoi doc. */
    public String describeChange(Profile normal) {
        Set<String> d = normal.differences(this);
        if (d.contains(Traits.STATUS)) {
            return "The status code changes from " + normal.trait(Traits.STATUS) + " to " + trait(Traits.STATUS) + ".";
        }
        if (d.contains(Traits.MARKER)) return "The value you send appears in the response.";
        if (d.contains(Traits.JSON_KEYS)) return "The JSON in the response has different keys.";
        if (d.contains(Traits.XML_TAGS)) return "The XML in the response has different elements.";
        if (d.contains(Traits.HEADERS)) return "The response has a different number of headers.";
        for (String k : d) if (k.startsWith(Traits.WORD)) return "The text '" + k.substring(Traits.WORD.length()) + "' appears a different number of times.";
        if (d.contains("time")) return "The response time changes from " + normal.trait("time") + " to " + trait("time") + ".";
        return "The response body changes.";
    }

    public boolean reflects(Profile normal) { return normal.differences(this).contains(Traits.MARKER); }

    public boolean onlySlower(Profile normal) { return normal.differences(this).equals(Set.of("time")); }
}
