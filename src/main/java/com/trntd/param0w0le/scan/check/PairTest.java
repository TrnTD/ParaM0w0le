package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.diff.Fingerprint;
import com.trntd.param0w0le.diff.Timing;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

import java.util.Locale;

/**
 * Gui hai request cung luc, nhieu lan, doi thu tu xen ke, de tim khac biet on dinh.
 * Khac biet noi dung can 5 lan, khac biet thoi gian can 100 lan.
 */
public final class PairTest {

    /** Trong request, chuoi nay duoc thay bang gia tri ngau nhien moi lan gui. */
    public static final String RANDOM = "$canary";

    private static final int MIN_BEFORE_GIVE_UP = 2;
    private static final int CONTENT_ROUNDS = 5;
    private static final int TIMING_ROUNDS = 100;
    private static final double ORDER_LEVEL = 0.5;

    private final Timing timesA;
    private final Timing timesB;
    private Exchange a;
    private Exchange b;
    private boolean contentDiffers;
    private boolean timingDiffers;
    private int rounds;
    private int slowerA;
    private int slowerB;

    private PairTest(int factor) {
        timesA = new Timing(factor);
        timesB = new Timing(factor);
    }

    public boolean contentDiffers() { return contentDiffers; }
    public boolean timingDiffers() { return timingDiffers; }
    public boolean differs() { return contentDiffers || timingDiffers; }
    public Exchange first() { return a; }
    public Exchange second() { return b; }
    public int rounds() { return rounds; }

    public String describe() {
        if (contentDiffers) return "Different answers " + rounds + " times out of " + rounds;
        return "One of the two was slower " + Math.max(slowerA, slowerB) + " times out of " + (slowerA + slowerB)
                + " (" + timesA + " against " + timesB + ")";
    }

    public static PairTest run(ScanContext c, Req left, Req right) {
        PairTest t = new PairTest(c.options().number("quantile factor"));
        t.loop(c, left, right);
        return t;
    }

    private void loop(ScanContext c, Req left, Req right) {
        Fingerprint group = new Fingerprint();
        boolean content = true;
        boolean timing = true;
        for (rounds = 0; rounds < TIMING_ROUNDS; rounds++) {
            if (!content && !timing || content && rounds >= CONTENT_ROUNDS) break;
            Req l = fill(left);
            Req r = fill(right);
            boolean leftFirst = rounds % 2 == 0;
            Exchange[] both = leftFirst ? c.sender().sendTogether(l, r) : c.sender().sendTogether(r, l);
            a = both[leftFirst ? 0 : 1];
            b = both[leftFirst ? 1 : 0];
            if (!a.resp().ok() && !b.resp().ok()) return;
            group.add(a);
            if (!a.resp().ok() || !b.resp().ok()) continue;
            if (firewallNoise(a.resp(), b.resp())) return;
            timesA.add(a.resp().millis());
            timesB.add(b.resp().millis());
            if (a.resp().millis() > b.resp().millis()) slowerA++; else slowerB++;
            if (content && (group.useless() || group.matches(b))) content = false;
            // HTTP/2 gui chung mot goi nen thu tu ve dang tin hon thoi gian
            boolean http2 = a.resp().head().startsWith("HTTP/2");
            if (rounds > MIN_BEFORE_GIVE_UP && timing && (http2 ? !steadyOrder() : timesA.overlaps(timesB))) timing = false;
        }
        contentDiffers = content && rounds >= CONTENT_ROUNDS;
        timingDiffers = timing && rounds >= TIMING_ROUNDS;
    }

    private static Req fill(Req r) {
        if (!r.contains(RANDOM)) return r;
        Req out = Req.parse(r.service(), r.text().replace(RANDOM, Rand.token()));
        return r.body().contains(RANDOM) ? out.withBody(out.body()) : out;
    }

    private boolean steadyOrder() {
        return 1 - Math.min(slowerA, slowerB) / (double) (slowerA + slowerB) * 2 > ORDER_LEVEL;
    }

    /** Cac tuong lua lon tra loi khac nhau mot cach ngau nhien, khong phai loi that. */
    private static boolean firewallNoise(Resp a, Resp b) {
        String server = a.header("Server") == null ? "" : a.header("Server").toLowerCase(Locale.ROOT);
        if (server.equals("akamaighost") && (a.contains("The requested URL \"") || a.contains("You don't have permission to access \""))) return true;
        boolean pair = a.status() == 421 && b.status() == 403 || a.status() == 403 && b.status() == 421;
        return pair && (server.equals("cloudflare") || server.equals("cloudfront"))
                && a.headerLines().size() < 9 && b.headerLines().size() < 9;
    }
}
