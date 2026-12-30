package com.trntd.param0w0le.scan.mutate;

import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;

public final class MutationScan implements Scan {

    @Override
    public void run(ScanContext c) {
        c.job().total(HeaderMutation.values().length);
        for (MutationProbe.Hit h : new MutationProbe(c).find(() -> c.job().addTested(1))) report(c, h);
    }

    public static void report(ScanContext c, MutationProbe.Hit h) {
        c.report(c.draft(h.mutation().id, "header mutation")
                .severity(Severity.INFO)
                .title("Header variant reaches the backend")
                .summary("A header written as '" + h.mutation().id + "' slips past the front end and is still read by the backend. "
                        + "This isn't exploitable on its own, but it can carry other headers through.")
                .good("A broken Content-Length written this way gives a different error than a plain one")
                .good("A valid Content-Length written this way gives the normal page")
                .evidence("Broken value, variant", h.backError())
                .evidence("Valid value, variant", h.backFine())
                .evidence("Broken value, plain", h.frontError())
                .evidence("Valid value, plain", h.fine()));
    }
}
