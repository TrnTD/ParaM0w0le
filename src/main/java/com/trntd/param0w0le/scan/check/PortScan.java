package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;

/** Cong trong header Host hien ra trong trang nhung cache khong nhin toi. */
public final class PortScan implements Scan {

    private static final String PORT = "41810";

    @Override
    public void run(ScanContext c) {
        c.job().total(1);
        Req clean = c.buster().apply(c.base());
        if (clean.contains(PORT)) return;
        Req poison = clean.withHeader("Host", c.base().service().host() + ":" + PORT);
        Exchange shown = c.send(poison);
        if (!shown.resp().contains(PORT)) return;

        ParamCheck.fill(c, poison);
        Exchange victim = c.send(clean);
        if (!victim.resp().contains(PORT)) return;
        c.report(c.draft("Host", "header").severity(Severity.HIGH).marker(PORT)
                .title("Cache ignores the port in Host")
                .summary("The port you send ends up in the cached page. Links on that page can point everyone to a closed port.")
                .good("The port appears in the response")
                .good("A request without the port still returned it")
                .evidence("Request without the port", victim)
                .evidence("Request that filled the cache", shown));
    }
}
