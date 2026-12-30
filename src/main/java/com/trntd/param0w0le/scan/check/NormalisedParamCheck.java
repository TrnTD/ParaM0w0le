package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

/** Cache giai ma gia tri truoc khi dung lam khoa. */
final class NormalisedParamCheck implements ParamCheck {

    @Override
    public ScanKind kind() { return ScanKind.NORMALISED_PARAM; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        String left = Rand.text(5);
        String right = Rand.text(3);
        String encoded = left + "%61" + right;
        String buster = Rand.token();
        Req poison = c.buster().apply(p.build(encoded), buster);
        Exchange shown = c.send(poison);
        if (!shown.resp().contains(encoded)) return;

        ParamCheck.fill(c, poison);
        Exchange victim = c.send(c.buster().apply(p.build(left + "a" + right), buster));
        if (!victim.resp().contains(encoded)) return;
        c.report(c.draft(p.name(), p.input()).severity(Severity.MEDIUM).marker(encoded)
                .title("Cache decodes param values")
                .summary("An encoded value and its decoded form share one cached page. This can break the page for others, "
                        + "and makes other bugs easier to exploit.")
                .good("The encoded value appears in the response as it was sent")
                .good("A request with the decoded value returned the encoded one")
                .evidence("Request with the decoded value", victim)
                .evidence("Request that filled the cache", shown));
    }
}
