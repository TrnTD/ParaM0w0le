package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.settings.Options;

import java.util.Locale;
import java.util.stream.Collectors;

/** Quyet dinh request nao dang scan, va hai request nao bi coi la giong nhau. */
final class ApiFilter {

    private ApiFilter() { }

    /** Rong neu duoc scan. */
    static String requestProblem(Req r, Options o) {
        if (o.on("filter HTTP") && !r.service().secure()) return "Not HTTPS";
        String want = o.text("filter");
        return want.isEmpty() || r.contains(want) ? "" : "The request doesn't contain the filter text";
    }

    static String responseProblem(Resp r, Options o) {
        String want = o.text("resp-filter");
        if (!want.isEmpty() && !r.contains(want)) return "The response doesn't contain the filter text";
        String type = o.text("mimetype-filter").toLowerCase(Locale.ROOT);
        return type.isEmpty() || r.contentType().contains(type) ? "" : "The response has another content type";
    }

    static String key(Req q, Resp r, Options o) {
        StringBuilder k = new StringBuilder(q.service().origin());
        if (o.on("key method")) k.append('|').append(q.method());
        if (o.on("key path")) k.append('|').append(q.path());
        if (!r.ok()) return k.toString();
        if (o.on("key status")) k.append('|').append(r.status());
        if (o.on("key content-type")) k.append('|').append(r.contentType());
        if (o.on("key server")) k.append('|').append(r.header("Server"));
        if (o.on("key header names")) {
            k.append('|').append(r.headerNames().stream().map(n -> n.toLowerCase(Locale.ROOT)).sorted().collect(Collectors.joining(",")));
        }
        return k.toString();
    }

    static boolean uncacheable(Resp r) {
        String cc = r.header("Cache-Control");
        String low = cc == null ? "" : cc.toLowerCase(Locale.ROOT);
        return low.contains("no-store") || low.contains("no-cache") || low.contains("private") || low.contains("max-age=0");
    }
}
