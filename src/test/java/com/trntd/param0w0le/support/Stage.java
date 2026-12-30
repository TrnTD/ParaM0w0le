package com.trntd.param0w0le.support;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Danh sach API co du moi tinh trang: dang chay, dang cho, tam dung, loi, xong, chua scan, da tick ma chua chay. */
public final class Stage {

    public final Lab lab = new Lab(DemoSite.site()).words("debug", "isAdmin", "x-forwarded-host", "page", "limit", "offset", "admin");
    public final List<ApiEntry> apis;

    public Stage() {
        List<Exchange> all = new ArrayList<>(DemoSite.requests());
        for (String path : List.of("/v1/orders?id=5", "/v1/customers/8841/subscriptions/monthly/invoices/2026/07/attachments/receipt.pdf?download=true&format=original&locale=en-GB", "/v1/ping", "/v1/export?type=csv")) {
            all.add(new Exchange(Lab.get(path).withService(new Service("api.shop.test", 443, true)).withHeader("Host", "api.shop.test"), Resp.none()));
        }
        apis = lab.engine.add(all, List.of(ScanKind.QUERY, ScanKind.HEADER, ScanKind.BODY)).added();
        lab.engine.start();
        lab.await();
        running(0, ScanKind.UNKEYED, 40);
        apis.get(0).put(new ScanJob(ScanKind.FAT_GET));
        apis.get(0).put(new ScanJob(ScanKind.NORMALISED_PARAM));
        running(3, ScanKind.COOKIE, 72);
        running(6, ScanKind.UNKEYED, 15);
        apis.get(6).paused(true);
        apis.get(5).job(ScanKind.QUERY).finish(JobState.FAILED, "No answer from the server");
        apis.get(4).put(ScanJob.ready(ScanKind.COOKIE));
        apis.get(4).put(ScanJob.ready(ScanKind.UNKEYED));
        lab.settings.set(List.of(apis.get(4)), ScanKind.COOKIE, "confirmations", 9);
        lab.settings.set(List.of(apis.get(4)), ScanKind.COOKIE, "max bucketsize", 128);
        for (int i = 11; i < 14; i++) for (ScanKind k : ScanKind.values()) apis.get(i).remove(k);
        apis.get(12).put(ScanJob.ready(ScanKind.HEADER));
        for (int i : new int[]{2, 10}) for (ScanKind k : ScanKind.values()) apis.get(i).remove(k);
        apis.get(10).paused(false);
        apis.get(10).put(ScanJob.ready(ScanKind.QUERY));
        apis.get(10).put(ScanJob.ready(ScanKind.HEADER));
        for (ScanKind k : ScanKind.values()) if (apis.get(14).job(k) == null) apis.get(14).put(ScanJob.saved(k, JobState.DONE, "", 10, 10, 30, 0));
        apis.get(7).tag().mark(Mark.YELLOW);
        apis.get(8).tag().note("Ask the owner before testing further");
        poisoned(apis.get(0));
        apis.get(9).put(new ScanJob(ScanKind.COOKIE));
        group("Checkout flow", 8, 0, 9, 4).going(true);
        group("Account", 1, 2, 12);
    }

    private ApiGroup group(String name, int... which) {
        return lab.engine.groups().create(apis.get(which[0]).req().service().origin(), name, IntStream.of(which).filter(i -> apis.get(i).req().service().equals(apis.get(which[0]).req().service())).mapToObj(apis::get).toList());
    }

    private void running(int api, ScanKind k, int percent) {
        ScanJob j = new ScanJob(k);
        j.total(100);
        j.addTested(percent);
        j.state(JobState.RUNNING);
        apis.get(api).put(j);
    }

    /** Ket qua giong bai lab "web cache poisoning with an unkeyed header". */
    private void poisoned(ApiEntry a) {
        String page = "<!DOCTYPE html>\n<html>\n<head>\n  <title>Shop</title>\n  <script src=\"https://%s/resources/js/tracking.js\"></script>\n</head>\n<body>\n  <h1>Orders</h1>\n  <p>Page 1 of 4</p>\n</body>\n</html>";
        Req normal = a.req();
        Resp was = resp(page.formatted("www.shop.test"), "miss");
        Resp bad = resp(page.formatted("zwrtxqva"), "hit");
        lab.engine.findings().restore(List.of(Finding.draft(ScanKind.UNKEYED, "x-forwarded-host", "header").severity(Severity.HIGH).title("The cached page keeps your value")
                .summary("The page loads its script from the host in this header, and the cache gives that page to other visitors.").marker("zwrtxqva")
                .normal(new Exchange(normal, was))
                .evidence("With the header", new Exchange(normal.withHeader("X-Forwarded-Host", "zwrtxqva"), bad))
                .evidence("Same request without it", new Exchange(normal, bad))
                .good("The value was still in the page after the header was removed").good("The difference stayed the same after 5 tries").bad("Not tried from another IP address")
                .finish(9_000, a)));
    }

    private static Resp resp(String body, String cache) {
        return Resp.parse("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nCache-Control: max-age=30\r\nX-Cache: " + cache + "\r\n\r\n" + body.replace("\n", "\r\n"), 20);
    }
}
