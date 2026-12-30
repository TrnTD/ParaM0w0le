package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/**
 * Do xem may chu truoc co sua header khong. Moi may chu co gioi han kich thuoc header;
 * neu header bi them hay bot n byte thi gioi han lech dung n byte.
 */
final class SizeRuler {

    private static final int MAX = 999_999;
    private static final int WINDOW = 32;
    private static final int REPEATS = 11;

    private final ScanContext c;
    private Req base;
    private int normalStatus;
    private int limit;
    private boolean countsName;
    private boolean ready;
    private boolean usable;

    SizeRuler(ScanContext c) { this.c = c; }

    void run(String header, Finding.Draft d) {
        if (!ready) {
            ready = true;
            usable = calibrate();
            if (!usable) c.debug("No steady header size limit, so header rewriting can't be measured");
        }
        if (!usable) return;
        measure(header, "wrtz", "", d);
        measure(header, "X-AAA\0AAA-X", " when it contains a null byte", d);
        measure(header, "X-AAA\rfoo:AAA-X", " when it contains a carriage return", d);
    }

    private boolean calibrate() {
        base = c.base().asHttp1().withoutLines(l -> l.length() > 1_000).withRawLine("A-Wrap: foo");
        normalStatus = status(base);
        if (normalStatus == 0) return false;
        for (boolean withName : new boolean[]{true, false}) {
            countsName = withName;
            int low = 1;
            int high = MAX;
            while (high - low > 1) {
                int mid = low + (high - low) / 2;
                if (at("X-Arbitrary", "a", mid).resp().status() == normalStatus) low = mid; else high = mid;
            }
            limit = high;
            if (limit < MAX && steady()) return true;
        }
        return false;
    }

    /** Gioi han phai dung y nhu nhau voi vai header ngau nhien. */
    private boolean steady() {
        for (int i = 1; i < 7; i++) {
            String name = "X-Y" + Rand.text(i * 2);
            String value = Rand.text(i);
            if (at(name, value, limit - 1).resp().status() != normalStatus) return false;
            if (at(name, value, limit).resp().status() == normalStatus) return false;
        }
        return true;
    }

    /** Gui header dem cho tong kich thuoc bang size. */
    private Exchange at(String name, String value, int size) {
        int pad = Math.max(1, size - value.length() - (countsName ? name.length() : 0));
        return send(base.withHeader(name, Rand.text(pad) + value));
    }

    private Exchange send(Req r) {
        // dau hieu tranh cache phai luon dai bang nhau, neu khong phep do se lech
        return c.sender().send(c.buster().apply(r, Rand.text(8)), true);
    }

    private int status(Req r) { return send(r).resp().status(); }

    private void measure(String name, String value, String when, Finding.Draft d) {
        if (!usable) return;
        Exchange under = at(name, value, limit - 1);
        Exchange over = at(name, value, limit);
        if (under.resp().status() != over.resp().status()) return;

        int localStatus = at(name, value, 0).resp().status();
        int low = limit - WINDOW;
        int high = limit + WINDOW;
        under = null;
        over = null;
        while (high - low > 1) {
            int mid = low + (high - low) / 2;
            Exchange e = at(name, value, mid);
            if (e.resp().status() == localStatus) {
                low = mid;
                under = e;
            } else {
                high = mid;
                over = e;
            }
        }
        int added = limit - high;
        if (under == null || localStatus != normalStatus && over == null) return;
        if (over == null) {
            d.good("The front end removes or replaces this header" + when).evidence("Header above the size limit", under);
            return;
        }
        if (added == 0 || !repeats(name, value, high)) {
            c.debug("The size limit isn't steady for " + name + ", so header rewriting is no longer measured");
            usable = false;
            return;
        }
        d.good("The front end makes this header " + Math.abs(added) + (Math.abs(added) == 1 ? " byte " : " bytes ")
                + (added > 0 ? "longer" : "shorter") + when);
        d.evidence("Just under the size limit", under);
        Req moved = under.req().withoutHeader("Host").withHeader("Host", under.req().header("Host"));
        if (c.sender().send(moved, true).resp().status() != under.resp().status()) d.good("Headers after this one are cut off" + when);
    }

    private boolean repeats(String name, String value, int edge) {
        for (int i = 0; i < REPEATS; i++) {
            if (at(name, value, edge - 1).resp().status() == at(name, value, edge).resp().status()) return false;
        }
        return true;
    }
}
