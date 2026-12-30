package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Rand;

/** Lam moi request thanh duy nhat de khong ai khac nhan phai trang thu nghiem. */
public final class CacheBuster {

    private final Options o;

    public CacheBuster(Options options) { this.o = options; }

    public Req apply(Req r) { return apply(r, Rand.token()); }

    public Req apply(Req r, String token) {
        Req out = r;
        if (o.on("include query-param in cachebusters")) out = out.appendQuery(token + "=1");
        if (o.on("include origin in cachebusters")) out = out.withHeader("Origin", "https://" + token + ".com");
        if (o.on("include via in cachebusters")) out = out.withHeader("Via", token);
        if (o.on("include path in cachebusters")) out = out.withTarget("/" + token + "/.." + out.target());
        if (o.on("misc header cachebusters")) {
            out = extend(out, "Accept", ", text/" + token);
            out = extend(out, "Accept-Encoding", ", " + token);
            out = extend(out, "User-Agent", " " + token);
        }
        String custom = o.text("custom header cachebuster");
        return custom.isEmpty() ? out : out.withHeader(custom, token);
    }

    private static Req extend(Req r, String name, String suffix) {
        String v = r.header(name);
        return v == null ? r : r.withHeader(name, v + suffix);
    }
}
