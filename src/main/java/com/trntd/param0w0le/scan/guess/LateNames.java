package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cac nhom ten lam server khong tra loi. De rieng cho scan chay tiep, het danh sach moi quay lai tim
 * dung ten nao gay ra. Luon gui tung request mot, cach nhau mot khoang, de khong ten nao bi do oan.
 */
final class LateNames {

    /** Thu mot nhom ten, cho nhieu nhat wait ms. False neu server khong tra loi. */
    interface Tester { boolean test(List<String> names, long wait); }

    private static final int PARTS = 16;
    /** Request binh thuong hong may lan lien tiep thi coi nhu server khong con tra loi. */
    private static final int DEAD = 3;
    /** Nhieu hon thi khung bang chung chi toan nut. */
    private static final int SHOWN = 12;

    private final ScanContext c;
    private final Prober prober;
    private final Tester tester;
    private final List<List<String>> groups = new ArrayList<>();
    private final Map<String, Exchange> silent = new LinkedHashMap<>();

    LateNames(ScanContext c, Prober prober, Tester tester) {
        this.c = c;
        this.prober = prober;
        this.tester = tester;
    }

    boolean any() { return !groups.isEmpty(); }

    void put(List<String> names) {
        groups.add(names);
        c.job().late(names);
        c.info("No answer for " + (names.size() == 1 ? Marker.nameOf(names.get(0)) : "a request with " + names.size() + " names") + ", trying again at the end");
        alive();
    }

    void run() {
        List<List<String>> all = List.copyOf(groups);
        groups.clear();
        c.info("Looking for the names that get no answer, among " + Text.plural(all.stream().mapToInt(List::size).sum(), "name"));
        for (List<String> g : all) {
            split(g);
            c.job().settled(g);
        }
        report();
    }

    private void split(List<String> names) {
        if (names.size() == 1) {
            alone(names.get(0));
            return;
        }
        int size = (names.size() + PARTS - 1) / PARTS;
        for (int i = 0; i < names.size(); i += size) {
            List<String> part = names.subList(i, Math.min(names.size(), i + size));
            gap();
            if (tester.test(part, prober.quickWait())) continue;
            alive();
            split(part);
        }
    }

    /** Cho het gio moi ket luan, de khong nham voi ten chi lam server tra loi cham. */
    private void alone(String name) {
        do {
            gap();
            if (tester.test(List.of(name), c.sender().longestWait())) return;
        } while (!alive());
        c.info("No answer for " + Marker.nameOf(name));
        silent.putIfAbsent(Marker.nameOf(name), new Exchange(prober.names().build(List.of(name)), Resp.none()));
    }

    private void gap() { c.sender().pause(c.options().number("timeout gap")); }

    /** Server con tra loi request binh thuong khong. Khong thi tam dung API cho toi khi nguoi dung bam Resume, va tra ve false. */
    private boolean alive() {
        for (int i = 0; i < DEAD; i++) {
            if (i > 0) gap();
            if (prober.once(List.of(Rand.text(6)), null, c.sender().longestWait()).answered()) return true;
        }
        c.warn("Paused: the server stopped answering, even without the names being tested");
        c.api().pause("The server stopped answering, even without the names being tested. It may be down or blocking you.");
        c.sender().pause(0);
        return false;
    }

    private void report() {
        if (silent.isEmpty()) return;
        String what = prober.type().label;
        boolean one = silent.size() == 1;
        Finding.Draft d = c.draft(String.join(Finding.BETWEEN, silent.keySet()), what).title(Finding.NO_ANSWER).severity(Severity.INFO)
                .summary("The server doesn't answer when " + (one ? "this " + what : "any of these " + silent.size() + " names") + " is in the request."
                        + " A firewall may be dropping it, or the API may really get stuck. Send one from Repeater to find out."
                        + (silent.size() > SHOWN ? " Only the first " + SHOWN + " requests are kept." : ""))
                .good((one ? "It" : "Each one") + " got no answer when sent alone")
                .good("The same request with a random name was answered right after");
        silent.entrySet().stream().limit(SHOWN).forEach(e -> d.evidence(e.getKey(), e.getValue()));
        silent.clear();
        if (c.options().on("poison only")) c.info("Not reported, only cache poisoning is: no answer for " + d.name()); else c.report(d);
    }
}
