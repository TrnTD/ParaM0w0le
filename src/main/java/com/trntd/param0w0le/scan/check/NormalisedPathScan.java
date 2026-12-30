package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/** Cache coi %3f trong duong dan la dau hoi. */
public final class NormalisedPathScan implements Scan {

    @Override
    public void run(ScanContext c) {
        c.job().total(1);
        Req base = c.base().appendQuery("cb=" + Rand.token());
        Exchange normal = c.send(base.appendQuery("cbx=zxcv"));
        Req poison = base.withTarget(base.target().replaceFirst("\\?", "%3f"));
        Exchange broken = c.send(poison);
        if (!normal.resp().ok() || !broken.resp().ok() || normal.resp().status() == broken.resp().status()) return;

        ParamCheck.fill(c, poison);
        Exchange victim = c.send(base);
        if (victim.resp().status() != broken.resp().status()) return;
        c.report(c.draft(c.base().path(), "path").normal(normal).severity(Severity.HIGH)
                .title("Cache decodes the path")
                .summary("A broken link with %3f instead of a question mark shares a cached page with the working one, so it can take the page down for others.")
                .good("The path with %3f returns " + broken.resp().status() + " instead of " + normal.resp().status())
                .good("After that, the normal path returned " + victim.resp().status() + " as well")
                .evidence("Normal path afterwards", victim)
                .evidence("Path with %3f", broken));
    }
}
