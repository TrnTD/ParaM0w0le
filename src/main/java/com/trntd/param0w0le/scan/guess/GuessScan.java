package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;

/** Do ten an: query param, header, cookie hoac body param, tuy theo kieu scan. */
public final class GuessScan implements Scan {

    @Override
    public void run(ScanContext c) {
        InputType type = InputType.of(c.job().kind(), c.base());
        try {
            new GuessSession(c, type).run();
        } catch (Prober.TunnelClosed e) {
            c.warn("Stopped: " + e.getMessage());
        }
    }
}
