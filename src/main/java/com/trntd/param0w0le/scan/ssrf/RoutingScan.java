package com.trntd.param0w0le.scan.ssrf;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.check.PairTest;
import com.trntd.param0w0le.util.Rand;

/** Header Host co khien may chu gui request sang noi khac khong. */
public final class RoutingScan implements Scan {

    private static final String BROWSER = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/118.0.5993.70 Safari/537.36";
    private static final int FEW = 100;
    private static final int MANY = 1_000;

    private ScanContext c;
    private Req base;

    @Override
    public void run(ScanContext context) {
        c = context;
        c.job().total(2);
        base = c.base().withMethod("GET").asHttp1().withHeader("User-Agent", BROWSER);
        String domain = HostNames.registrable(c.base().service().host());
        boolean found = probe(HostNames.SLOT + "." + domain, true);
        c.job().addTested(1);
        // chi thu dang noi lien khi da biet may chu nhan moi ten mien con
        if (found) probe(HostNames.SLOT + domain, false);
        c.job().addTested(1);
    }

    private Req host(String h) { return base.withHeader("Host", h); }

    private boolean probe(String template, boolean subdomain) {
        String wrong = HostNames.wrong(template);
        Req good = host(template.replace(HostNames.SLOT, PairTest.RANDOM));
        String shown = template.replace(HostNames.SLOT, subdomain ? "*" : "anything");
        Finding.Draft d = c.draft(shown, "Host header").severity(Severity.HIGH)
                .title(subdomain ? "Routes any subdomain" : "Routes any domain with this ending")
                .summary("The server treats " + shown + " in the Host header differently from other domains. "
                        + "It may forward requests to hosts you can't reach yourself.");
        boolean confirmed = false;
        int names = FEW;

        PairTest suffix = PairTest.run(c, good, host(wrong.replace(HostNames.SLOT, PairTest.RANDOM)));
        if (suffix.differs()) {
            add(d, suffix, "A made-up name under the target gets a different answer than one outside it. ", "Name under the target", "Name outside it");
            Req same = host(template.replace(HostNames.SLOT, "ss" + Rand.token()));
            for (int i = 0; i < 4; i++) {
                if (!c.send(same).resp().ok()) return true;
                c.sender().pause(1_000);
            }
            PairTest cached = PairTest.run(c, good, same);
            if (cached.timingDiffers()) {
                confirmed = true;
                names = MANY;
                add(d, cached, "A name used before is answered faster than a new one, as DNS lookups are. ", "New name", "Name used before");
            }
        } else if (c.options().on("overlong-detection")) {
            String plain = template.replace(HostNames.SLOT, "");
            PairTest tooLong = PairTest.run(c, host(label(plain, true)), host(label(wrong.replace(HostNames.SLOT, ""), true)));
            if (tooLong.differs()) {
                confirmed = true;
                add(d, tooLong, "A name that is too long for DNS gets a different answer under the target than outside it. ",
                        "Too long, under the target", "Too long, outside it");
            }
        }
        if (!confirmed) return suffix.differs() && report(d.severity(Severity.LOW).bad("Couldn't confirm that the server looks the name up"));

        String plain = template.replace(HostNames.SLOT, "");
        PairTest lengths = PairTest.run(c, host(label(plain, true)), host(label(plain, false)));
        if (lengths.differs()) add(d, lengths, "A name too long for DNS gets a different answer than one that just fits. ", "One character too long", "Just fits");
        report(d);
        if (subdomain && c.options().on("auto-scan for proxyable destinations")) new HostMiner(c).mine(names);
        return true;
    }

    /** ".example.com" can mot nhan dau de keo dai. */
    private static String label(String host, boolean tooLong) {
        return HostNames.pad(host, tooLong);
    }

    private boolean report(Finding.Draft d) {
        c.report(d);
        return true;
    }

    private static void add(Finding.Draft d, PairTest t, String text, String left, String right) {
        d.good(text + t.describe()).evidence(left, t.first()).evidence(right, t.second());
    }
}
