package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/** Giau ban sao thu hai cua param sau dau cham phay cua utm_content. */
final class RailsCheck implements ParamCheck {

    @Override
    public ScanKind kind() { return ScanKind.RAILS; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        if (!ParamCheck.cacheable(base) || !p.input().equals("query param")) return;
        String canary = Rand.text(8);
        String buster = Rand.token();
        Req poison = c.buster().apply(p.build(p.value() + "&utm_content=x;" + p.name() + "=" + canary), buster);
        Exchange shown = c.send(poison);
        if (!shown.resp().contains(canary)) return;

        ParamCheck.fill(c, poison);
        Exchange victim = c.send(c.buster().apply(p.build(p.value()), buster));
        if (!victim.resp().contains(canary)) return;
        c.report(c.draft(p.name(), p.input()).severity(Severity.HIGH).marker(canary)
                .title("Param can be hidden from the cache")
                .summary("A second copy of the param after utm_content and a semicolon is read by the server but not by the cache. "
                        + "Other users can be served your value.")
                .good("The hidden value appears in the response")
                .good("A request without the hidden value still returned it")
                .evidence("Request without the value", victim)
                .evidence("Request that filled the cache", shown));
    }
}
