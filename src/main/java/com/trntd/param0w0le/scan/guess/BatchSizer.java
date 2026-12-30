package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

import java.util.ArrayList;
import java.util.List;

/** Tim so ten nhieu nhat gui duoc trong mot request ma may chu van tra loi nhu binh thuong. */
final class BatchSizer {

    private static final long SLOW_MS = 5_000;

    private final ScanContext c;
    private final Prober prober;

    BatchSizer(ScanContext c, Prober prober) {
        this.c = c;
        this.prober = prober;
    }

    int find(Profile normal) {
        int forced = c.options().number("force bucketsize");
        if (forced > 0) return forced;
        int max = c.options().number("max bucketsize");
        int size = Math.min(max, switch (prober.type()) {
            case FORM, MULTIPART -> 128;
            case HEADER -> 8;
            case QUERY -> 16;
            default -> 32;
        });
        int good = 1;
        while (size <= max) {
            List<String> trial = randomNames(size);
            Profile p = prober.once(trial, null, prober.quickWait());
            boolean slow = p.first().resp().millis() > SLOW_MS;
            if (!p.answered() || !normal.accepts(p) && !normal.accepts(p.add(prober.probe(trial, null)).add(prober.probe(trial, null)))) {
                // kich thuoc dau tien da qua lon thi giam dan cho toi khi vua
                if (good > 1 || size == 1) break;
                max = Math.max(1, size - 1);
                size = Math.max(1, size / 2);
                continue;
            }
            good = size;
            prober.learnSpeed(p);
            if (slow) {
                c.info("Sending " + good + " names per request because the server is slow");
                break;
            }
            size *= 2;
        }
        return good;
    }

    private List<String> randomNames(int n) {
        int length = c.options().number("max param length");
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(Rand.text(Math.max(2, length)));
        return out;
    }
}
