package com.trntd.param0w0le.scan.ssrf;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.guess.Wordlists;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Json;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Gom ten mien con can thu, theo thu tu: rieng cho ten mien, tra cuu, cua nguoi dung, co san. */
final class HostList {

    private static final Service LOOKUP = new Service("ip.thc.org", 443, true);

    private HostList() { }

    static List<String> of(ScanContext c, String domain) {
        Options o = c.options();
        Set<String> out = new LinkedHashSet<>(file(c, o.text("subdomains-specific").replace("$domain", domain)));
        if (o.on("external subdomain lookup")) out.addAll(lookup(c, domain));
        out.addAll(file(c, o.text("subdomains-generic")));
        if (o.on("subdomains-builtin")) out.addAll(Wordlists.builtIn(Wordlists.SUBDOMAINS));
        out.removeIf(s -> s.contains("*") || s.equals("_dmarc"));
        return new ArrayList<>(out);
    }

    private static List<String> file(ScanContext c, String path) {
        if (path.isBlank()) return List.of();
        try {
            return Wordlists.file(path);
        } catch (IOException | RuntimeException e) {
            c.warn("Can't read the subdomain list " + path);
            return List.of();
        }
    }

    /** Chi chay khi nguoi dung bat, vi gui ten mien cua target cho ben thu ba. */
    private static List<String> lookup(ScanContext c, String domain) {
        Req r = Req.parse(LOOKUP, "POST /api/v1/lookup/subdomains HTTP/1.1\r\nHost: ip.thc.org\r\nContent-Type: application/json\r\n\r\n")
                .withBody("{\"domain\":\"" + domain + "\",\"limit\":0}");
        Exchange e = c.send(r);
        List<String> out = new ArrayList<>();
        if (Json.parse(e.resp().body()) instanceof Json.Obj root && root.map().get("domains") instanceof Json.Arr all) {
            for (Json.Node n : all.items()) {
                if (n instanceof Json.Obj o && o.map().get("domain") instanceof Json.Str s && s.value().endsWith("." + domain)) {
                    out.add(s.value().substring(0, s.value().length() - domain.length() - 1));
                }
            }
        } else {
            c.warn("The online subdomain lookup gave no usable answer");
        }
        return out;
    }
}
