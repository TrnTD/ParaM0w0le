package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/** May chu doc param trong body cua GET, con cache thi khong nhin body. */
final class FatGetCheck implements ParamCheck {

    @Override
    public ScanKind kind() { return ScanKind.FAT_GET; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        if (!ParamCheck.cacheable(base) || !p.input().equals("query param")) return;
        String canary = Rand.token();
        Req poison = c.buster().apply(moveToBody(p.build(p.value() + canary)));
        Exchange shown = c.send(poison);
        if (!shown.resp().contains(canary)) return;

        ParamCheck.fill(c, poison);
        Exchange victim = c.send(poison.withBody(poison.body().replace(canary, "")));
        if (!victim.resp().contains(canary)) return;
        c.report(c.draft(p.name(), p.input()).severity(Severity.HIGH).marker(canary)
                .title("Cache ignores the body of GET requests")
                .summary("The server reads params from the body of a GET request, but the cache doesn't. Other users can be served your value.")
                .good("The value appears in the response when sent in the body")
                .good("The same request was sent " + (FILL + 1) + " times to fill the cache")
                .good("A request without the value still returned it")
                .evidence("Request without the value", victim)
                .evidence("Request that filled the cache", shown));
    }

    private static Req moveToBody(Req r) {
        return r.withTarget(r.path()).withMethod("GET")
                .withHeader("Content-Type", "application/x-www-form-urlencoded")
                .withBody(r.query())
                .withHeader("X-HTTP-Method-Override", "POST")
                .withHeader("X-HTTP-Method", "POST")
                .withHeader("X-Method-Override", "POST");
    }
}
