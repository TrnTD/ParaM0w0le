package com.trntd.param0w0le.scan.mutate;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.ScanContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Tim cach viet header ma may chu truoc khong nhan ra nhung may chu sau lai hieu.
 * Cach thu: gui Content-Length sai o dang bien the. Loi khac voi loi binh thuong nghia la may chu sau da doc no.
 */
public final class MutationProbe {

    public record Hit(HeaderMutation mutation, Exchange frontError, Exchange fine, Exchange backError, Exchange backFine) { }

    private static final String VALID = "Content-Length: 0";
    private static final String INVALID = "Content-Length: z";

    private final ScanContext c;
    private final Req base;

    public MutationProbe(ScanContext c) {
        this.c = c;
        this.base = c.base().asHttp1().withoutHeader("Content-Length").withBodyKeepingLength("");
    }

    /** Danh sach rong nghia la khong co, hoac khong tao duoc loi de doi chieu. */
    public List<Hit> find(Runnable onStep) {
        List<Hit> hits = new ArrayList<>();
        Exchange frontError = send(INVALID);
        Exchange fine = send(VALID);
        if (!frontError.resp().ok() || !fine.resp().ok()) {
            c.debug("No answer while testing header mutations");
            return hits;
        }
        if (alike(frontError.resp(), fine.resp())) {
            c.debug("The server accepts a broken Content-Length, so mutations can't be compared");
            return hits;
        }
        for (HeaderMutation m : HeaderMutation.values()) {
            Exchange bad = send(m.apply(INVALID));
            onStep.run();
            if (!bad.resp().ok() || alike(frontError.resp(), bad.resp()) || alike(fine.resp(), bad.resp())) continue;
            Exchange good = send(m.apply(VALID));
            if (alike(fine.resp(), good.resp())) hits.add(new Hit(m, frontError, fine, bad, good));
        }
        return hits;
    }

    private Exchange send(String line) { return c.sender().send(c.buster().apply(base).withRawLine(line), true); }

    /** Cung ma trang thai va do dai lech khong qua 10%. */
    static boolean alike(Resp a, Resp b) {
        if (!a.ok() || !b.ok() || a.status() != b.status()) return false;
        int x = a.body().length();
        int y = b.body().length();
        if (x == 0 || y == 0) {
            x = a.text().length();
            y = b.text().length();
        }
        return y > 9L * x / 10 && y < 11L * x / 10 || x == y;
    }
}
