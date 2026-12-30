package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/** Param hoac ca query string khong nam trong khoa cache. */
final class UnkeyedParamCheck implements ParamCheck {

    @Override
    public ScanKind kind() { return ScanKind.UNKEYED; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        if (!ParamCheck.cacheable(base)) return;
        // moi lan mot gia tri rieng, de trang con ban tu lan truoc khong gay nham param
        String canary = Rand.text(8);
        String other = Rand.text(8);
        String buster = Rand.token();
        Req poison = c.buster().apply(p.build(canary), buster);
        Exchange shown = c.send(poison);
        if (!shown.resp().contains(canary)) return;

        ParamCheck.fill(c, poison);
        Req victimReq = p.build(other);
        Exchange victim = c.send(c.buster().apply(victimReq, buster));
        if (!victim.resp().contains(canary)) return;

        if (victim.resp().contains(other)) {
            c.report(start(c, p, canary, shown, victim).severity(Severity.HIGH)
                    .title("Page mixes two requests")
                    .summary("The second response contains values from both requests. An internal cache may store parts of the page.")
                    .good("Both values were in the same response"));
        }
        Exchange elsewhere = c.send(c.buster().apply(victimReq, buster + "2"));
        if (elsewhere.resp().contains(canary)) {
            c.report(start(c, p, canary, shown, elsewhere).severity(Severity.HIGH)
                    .title("Cache ignores the query string")
                    .summary("The cached page is the same whatever the query string is, so one request can change the page for everyone.")
                    .good("A different query string still returned the cached value"));
        } else {
            c.report(start(c, p, canary, shown, victim).severity(Severity.HIGH)
                    .title("Cache ignores this param")
                    .summary("The page changes with this param, but the cache doesn't look at it. Other users can be served your value.")
                    .good("The value goes away when another part of the query string changes"));
        }
    }

    private static Finding.Draft start(ScanContext c, InsertionPoint p, String canary, Exchange shown, Exchange victim) {
        return c.draft(p.name(), p.input()).marker(canary)
                .good("The value appears in the response")
                .good("The same request was sent " + (FILL + 1) + " times to fill the cache")
                .good("A request with another value still returned the first one")
                .evidence("Request without the value", victim)
                .evidence("Request that filled the cache", shown);
    }
}
