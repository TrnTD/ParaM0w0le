package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.check.NormalisedPathScan;
import com.trntd.param0w0le.scan.check.ParamChecks;
import com.trntd.param0w0le.scan.check.ParamScan;
import com.trntd.param0w0le.scan.check.PortScan;
import com.trntd.param0w0le.scan.guess.GuessScan;
import com.trntd.param0w0le.scan.mutate.MutationScan;
import com.trntd.param0w0le.scan.ssrf.HostNames;
import com.trntd.param0w0le.scan.ssrf.InternalHostScan;
import com.trntd.param0w0le.scan.ssrf.RoutingScan;
import com.trntd.param0w0le.settings.Options;

/** Noi moi kieu scan voi lop thuc hien, va cho biet khi nao mot scan khong hop voi mot API. */
public final class Scans {

    private Scans() { }

    public static Scan create(ScanKind kind) {
        return switch (kind) {
            case QUERY, HEADER, COOKIE, BODY -> new GuessScan();
            case UNKEYED, FAT_GET, NORMALISED_PARAM, RAILS, INJECTION, TRANSFORM -> new ParamScan(ParamChecks.of(kind));
            case NORMALISED_PATH -> new NormalisedPathScan();
            case PORT -> new PortScan();
            case SSRF -> new RoutingScan();
            case SSRF_EXPLOIT -> new InternalHostScan();
            case MUTATION -> new MutationScan();
        };
    }

    /** Ly do bo qua, viet cho nguoi dung doc. Chuoi rong nghia la chay duoc. */
    public static String whyNot(ScanKind kind, ApiEntry api, Options o) {
        boolean hasBody = !api.req().body().isEmpty();
        boolean sendsBody = api.req().method().matches("POST|PUT|PATCH");
        return switch (kind) {
            case BODY -> hasBody || sendsBody ? wordlists(o) : "Needs a request with a body";
            case QUERY, HEADER, COOKIE -> wordlists(o);
            case UNKEYED, FAT_GET, RAILS -> api.req().method().startsWith("P") ? "Needs a GET request" : params(kind, api, o);
            case NORMALISED_PARAM, INJECTION, TRANSFORM -> params(kind, api, o);
            case SSRF, SSRF_EXPLOIT -> HostNames.problem(api.req().service().host());
            default -> "";
        };
    }

    private static String params(ScanKind kind, ApiEntry api, Options o) {
        boolean queryOnly = kind == ScanKind.FAT_GET || kind == ScanKind.RAILS;
        boolean any = InsertionPoints.of(api.req(), o).stream().anyMatch(p -> !queryOnly || p.input().equals("query param"));
        return any ? "" : queryOnly ? "No query params to check" : "No params to check";
    }

    private static String wordlists(Options o) {
        boolean any = o.on("use basic wordlist") || o.on("use bonus wordlist") || o.on("use assetnote params")
                || o.on("use custom wordlist") || o.on("request") || o.on("response-headers") || o.on("response-body")
                || o.on("bruteforce");
        return any ? "" : "No wordlist is on";
    }
}
