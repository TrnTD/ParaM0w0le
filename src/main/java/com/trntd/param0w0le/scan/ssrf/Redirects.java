package com.trntd.param0w0le.scan.ssrf;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.scan.ScanContext;

import java.net.URI;

/** Di theo chuyen huong, nhung chi khi van o cung ten mien da gui trong Host. */
final class Redirects {

    private static final int MAX = 4;

    private Redirects() { }

    static boolean is(Exchange e) { return e.resp().status() / 100 == 3; }

    /** Duong dan moi, hoac null neu chuyen sang noi khac. */
    static String path(Exchange e) {
        String to = e.resp().header("Location");
        if (!is(e) || to == null) return null;
        String host = e.req().header("Host");
        if (!to.startsWith("/")) {
            if (!to.startsWith("http://" + host) && !to.startsWith("https://" + host)) return null;
            try {
                to = URI.create(to).getRawPath();
            } catch (IllegalArgumentException x) {
                return null;
            }
        }
        return to == null || to.isEmpty() || to.equals("/") ? null : to;
    }

    static Exchange follow(ScanContext c, Exchange e) {
        Exchange at = e;
        for (int i = 0; i < MAX; i++) {
            String path = path(at);
            if (path == null) break;
            Exchange next = c.send(at.req().withTarget(path));
            if (!next.resp().ok()) break;
            at = next;
        }
        return at;
    }
}
