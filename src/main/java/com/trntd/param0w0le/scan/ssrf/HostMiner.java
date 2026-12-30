package com.trntd.param0w0le.scan.ssrf;

import com.trntd.param0w0le.diff.Fingerprint;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Thu ten mien con trong header Host, tim host chi vao duoc qua may chu nay. */
final class HostMiner {

    private static final List<String> BLOCK_PAGES = List.of("DNS points to local or disallowed IP",
            "You don't have permission to access \"", "The requested URL \"&#91;no&#32;URL&#93;\", is invalid.",
            "CNAME Cross-User Banned | Cloudflare");
    /** Header hay thieu mot cach binh thuong, khong dang chu y. */
    private static final Set<String> DULL = Set.of("content-length", "age", "x-cache", "set-cookie", "connection",
            "accept-ranges", "etag", "alt-svc");
    private static final int MORE_IF_HIDDEN = 1_000;
    private static final int MORE_IF_DIFFERENT = 100;

    private final ScanContext c;
    private final Service service;
    private final String domain;
    private final Req base;

    HostMiner(ScanContext c) {
        this.c = c;
        this.service = c.base().service();
        this.domain = HostNames.registrable(service.host());
        Req r = c.base().withMethod("GET").withBodyKeepingLength("").withHeader("Content-Length", "0");
        this.base = c.options().on("inherit request path") ? r : r.withTarget("/");
    }

    private Exchange ask(String host) { return c.send(base.withHeader("Host", host)); }

    void mine(int limit) {
        List<String> names = HostList.of(c, domain);
        boolean all = c.options().on("deep-scan");
        c.job().addTotal(all ? names.size() : Math.min(limit, names.size()));
        c.info("Trying " + Text.plural(all ? names.size() : Math.min(limit, names.size()), "subdomain") + " of " + domain);
        Fingerprint unknown = new Fingerprint(ask(Rand.token() + "." + domain));
        Fingerprint unknownNested = new Fingerprint(ask(Rand.token() + "." + Rand.token() + "." + domain));
        List<Fingerprint> seen = new ArrayList<>();
        int max = limit;
        for (int i = 0; i < names.size() && (all || i < max); i++) {
            String name = names.get(i);
            String host = name + "." + domain;
            c.job().addTested(1);
            if (host.equals(service.host())) continue;
            Exchange proxied = ask(host);
            if (boring(proxied) || unknown.matches(proxied) || name.contains(".") && unknownNested.matches(proxied)
                    || seen.stream().anyMatch(f -> f.matches(proxied))) continue;
            seen.add(new Fingerprint(proxied));
            int more = compare(host, proxied);
            if (more > 0 && !all) c.job().addTotal(Math.max(0, Math.min(names.size(), max + more) - Math.min(names.size(), max)));
            max += more;
        }
    }

    private boolean boring(Exchange e) {
        int s = e.resp().status();
        if (s == 0 || s == 421 || s == 429) return true;
        if (c.options().on("mining: filter 500s") && s >= 500 && s != 525) return true;
        return BLOCK_PAGES.stream().anyMatch(e.resp()::contains);
    }

    /** So voi khi vao thang host do. Tra ve so ten nen thu them. */
    private int compare(String host, Exchange proxied) {
        if (Redirects.is(proxied) && Redirects.path(proxied) == null) return 0;
        Exchange direct = c.send(proxied.req().withService(new Service(host, service.port(), service.secure())));
        Exchange inside = Redirects.follow(c, proxied);
        if (Redirects.is(inside)) return 0;
        if (!direct.resp().ok()) {
            c.report(draft(host, inside, direct).severity(Severity.HIGH)
                    .title("Reaches an internal host")
                    .summary(host + " can't be reached directly, but this server returns its page when the name is in the Host header.")
                    .good("Asking " + host + " directly got no answer"));
            return MORE_IF_HIDDEN;
        }
        Exchange outside = Redirects.is(proxied) ? Redirects.follow(c, direct) : direct;
        List<String> diff = new Fingerprint(inside).differences(outside);
        if (diff.isEmpty()) return 0;
        String missing = "";
        if (diff.equals(List.of(Fingerprint.HEADERS))) {
            missing = missingHeaders(inside.resp(), outside.resp());
            if (missing.isEmpty()) return 0;
        }
        Finding.Draft d = draft(host, inside, outside).severity(Severity.MEDIUM)
                .title("Reaches a host by another route")
                .summary(host + " gives a different page through this server than when asked directly. The route may skip its own protections.")
                .good("Different " + String.join(", ", diff));
        if (!missing.isEmpty()) d.good("Missing headers: " + missing);
        c.report(d);
        return MORE_IF_DIFFERENT;
    }

    private Finding.Draft draft(String host, Exchange inside, Exchange outside) {
        String title = Fingerprint.title(inside.resp());
        Finding.Draft d = c.draft(host, "Host header").evidence("Through this server", inside);
        if (outside.resp().ok()) d.evidence("Asked directly", outside);
        return title.isEmpty() ? d : d.good("Page title: " + Text.cut(title, 60));
    }

    private static String missingHeaders(Resp inside, Resp outside) {
        List<String> have = inside.headerNames().stream().map(h -> h.toLowerCase(Locale.ROOT)).toList();
        return String.join(", ", outside.headerNames().stream().map(h -> h.toLowerCase(Locale.ROOT))
                .filter(h -> !have.contains(h) && !DULL.contains(h)).distinct().toList());
    }
}
