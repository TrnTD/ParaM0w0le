package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.guess.Prober;
import com.trntd.param0w0le.util.Rand;

import java.util.ArrayList;
import java.util.List;

/** Thu xem input vua tim thay co lam ban cache khong. Luon dung dia chi rieng nen khong ai khac gap trang nay. */
final class CachePoisonProbe {

    private static final List<String> SUFFIXES = List.of("index.php/zxcvk.jpg", "zxcvk.jpg");
    private static final String SPLIT = "zxcv\rvcz";

    private final ScanContext c;
    private final Prober prober;
    private final String entry;
    private final String name;
    private final String canary;

    CachePoisonProbe(ScanContext c, Prober prober, FoundInput f) {
        this.c = c;
        this.prober = prober;
        this.entry = f.entry();
        this.name = f.name();
        this.canary = c.options().text("canary");
    }

    /** True neu da bao mot ket qua lam ban cache. */
    boolean run(FoundInput f) {
        Req base = c.base();
        Req test = with(entry);
        int effort = CacheSigns.visible(c.api().resp()) ? 10 : 5;
        for (int i = 0; i < 5 && effort == 5; i++) {
            if (CacheSigns.visible(c.sendFresh(test).resp())) effort = 30;
        }
        Exchange sample = c.sendFresh(test);
        boolean reflected = !canary.isEmpty() && sample.resp().contains(canary);
        boolean statusChanges = f.failed().first().resp().status() != sample.resp().status();
        List<String> suffixes = reflected ? suffixes(test) : List.of("");
        int missing = c.send(base.appendPath(Rand.token() + ".jpg")).resp().status();

        for (int round = 1; round < effort; round++) {
            for (String s : suffixes) if (reflected && reflectedValue(s, round, effort)) return true;
            if (statusChanges && round % 3 == 1 && statusCode(missing, Math.min(effort, 5 + round))) return true;
        }
        return !reflected && !statusChanges && c.options().on("twitchy cache poison") && anyDifference(effort);
    }

    private Req with(String e) { return prober.names().build(List.of(e)); }

    /** Duoi file anh hay bi cache hon, nen thu them neu gia tri van hien ra. */
    private List<String> suffixes(Req test) {
        List<String> out = new ArrayList<>(List.of(""));
        String fallback = null;
        for (String s : SUFFIXES) {
            Exchange e = c.sendFresh(test.appendPath(s));
            if (!e.resp().contains(canary)) continue;
            if (e.resp().status() == 200) out.add(s); else fallback = s;
        }
        if (out.size() == 1 && fallback != null) out.add(fallback);
        return out;
    }

    private boolean reflectedValue(String suffix, int round, int effort) {
        String token = Rand.token();
        Req poison = c.buster().apply(with(entry).appendPath(suffix), token);
        Req victim = c.buster().apply(c.base().appendPath(suffix), token);
        for (int j = effort - round; j < effort; j++) c.send(poison);
        for (int j = effort - round; j < effort; j += 3) {
            Exchange e = c.send(victim);
            if (!e.resp().contains(canary)) continue;
            Exchange split = c.sendFresh(with(name + "~" + SPLIT).appendPath(suffix));
            boolean severe = split.resp().head().contains(SPLIT);
            report(c.draft(name, prober.type().label).severity(Severity.HIGH)
                    .title(severe ? "Poisons the cache, headers included" : "Poisons the cache")
                    .summary("The value is stored in the cached page, and users who never send this " + prober.type().label + " get it back.")
                    .marker(canary)
                    .good("The value appears in the response")
                    .good("The same request was sent " + (round == 1 ? "once" : round + " times") + " to fill the cache")
                    .good("A request without the value still returned it")
                    .evidence("Request without the value", e));
            return true;
        }
        return false;
    }

    private boolean statusCode(int missing, int times) {
        String page = Rand.token() + ".jpg";
        Req poison = with(entry.contains("~") || !name.equals("x-original-url") ? entry : name + "~/").appendPath(page);
        Req victim = c.base().appendPath(page);
        int set = 0;
        for (int j = 0; j < times; j++) set = c.send(poison).resp().status();
        // tra loi cho nan nhan phai giong trang bi dau doc, khong chi khac trang 404
        if (set == missing) return false;
        for (int j = 0; j < 3; j++) {
            Exchange e = c.send(victim);
            if (e.resp().status() != set) continue;
            report(c.draft(name, prober.type().label).severity(Severity.HIGH)
                    .title("Changes a cached status code")
                    .summary("The status code this " + prober.type().label + " causes is stored in the cache and served to users who never send it.")
                    .good("A page that should return " + missing + " returned " + set + " from the cache")
                    .evidence("Request without the value", e));
            return true;
        }
        return false;
    }

    private boolean anyDifference(int effort) {
        String page = Rand.token() + ".jpg";
        Req poison = with(entry).appendPath(page);
        for (int j = 0; j < effort; j++) c.send(poison);
        Req clean = with("z" + name + "z");
        Exchange victim = c.send(clean.appendPath(page));
        Profile got = Profile.of(victim, c.options());
        Profile usual = new Profile();
        for (int i = 0; i < 10; i++) {
            usual.add(Profile.of(c.send(clean.appendPath(Rand.token() + ".jpg")), c.options()));
            if (usual.accepts(got)) return false;
        }
        if (got.onlySlower(usual)) return false;
        report(c.draft(name, prober.type().label).severity(Severity.MEDIUM)
                .title("May poison the cache")
                .summary("A page requested after this " + prober.type().label + " was sent differs from every other page. Check it by hand.")
                .good(got.describeChange(usual))
                .bad("The value itself isn't in the response, so this may be a false positive")
                .evidence("Request without the value", victim));
        return true;
    }

    private void report(Finding.Draft d) { c.report(d); }
}
