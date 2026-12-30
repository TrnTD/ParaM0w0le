package com.trntd.param0w0le.model;

import java.util.Arrays;
import java.util.List;

/** Cac kieu scan. Thu tu khai bao la thu tu hien tren man hinh, con thu tu chay thi tung API tu giu. */
public enum ScanKind {
    QUERY("query", ScanGroup.GUESS, "Query params", "Guess query params", Unit.API,
            "URL params the API accepts but never mentions", "",
            "Finds URL params the API accepts but never mentions, by sending many names in one request."),
    HEADER("header", ScanGroup.GUESS, "Headers", "Guess headers", Unit.API,
            "Request headers that change the response, such as X-Forwarded-Host", "",
            "Finds request headers that change the response, such as X-Forwarded-Host."),
    COOKIE("cookie", ScanGroup.GUESS, "Cookies", "Guess cookies", Unit.API,
            "Cookies the API reads but never sets", "",
            "Finds cookies the API reads but never sets."),
    BODY("body", ScanGroup.GUESS, "Body params", "Guess body params", Unit.API,
            "Form fields, JSON keys and XML elements the API accepts", "",
            "Finds form fields, JSON keys and XML elements the API accepts. Needs a request with a body."),
    UNKEYED("unkeyed", ScanGroup.CACHE, "Unkeyed param", "Unkeyed param", Unit.PARAM,
            "Whether the cache ignores a param", Warn.POISON,
            "Checks whether the cache ignores a param. Sends a marker value until it is cached, then asks again without it."),
    FAT_GET("fatget", ScanGroup.CACHE, "Fat GET", "fat GET", Unit.PARAM,
            "Whether a param in the body of a GET request ends up in the cache", Warn.POISON,
            "Moves a param into the body of a GET request, then checks whether the cached page kept it."),
    NORMALISED_PARAM("normparam", ScanGroup.CACHE, "Normalised param", "normalised param", Unit.PARAM,
            "Whether an encoded value and its decoded form are the same page", Warn.POISON,
            "Checks whether the cache treats an encoded value and its decoded form as the same page."),
    NORMALISED_PATH("normpath", ScanGroup.CACHE, "Normalised path", "normalised path", Unit.API,
            "Whether the cache treats %3f in the path as a question mark", Warn.POISON,
            "Checks whether the cache treats %3f in the path as a question mark."),
    RAILS("rails", ScanGroup.CACHE, "Rails param cloaking", "rails param cloaking scan", Unit.PARAM,
            "Whether a second copy of a param can hide behind utm_content", Warn.POISON,
            "Hides a second copy of a param behind utm_content with a semicolon, then checks whether the server reads it and the cache doesn't."),
    PORT("port", ScanGroup.CACHE, "Unkeyed port", "port-DoS", Unit.API,
            "Whether the cache ignores the port in the Host header", Warn.POISON,
            "Adds a port to the Host header, then checks whether the cached page kept it."),
    SSRF("ssrf", ScanGroup.SERVER, "Detect scoped SSRF", "Detect scoped-SSRF", Unit.TARGET,
            "Whether a made-up subdomain in the Host header reroutes the request", "",
            "Checks whether a made-up subdomain in the Host header makes the server send the request somewhere else."),
    SSRF_EXPLOIT("ssrfx", ScanGroup.SERVER, "Exploit scoped SSRF", "Exploit scoped-SSRF", Unit.TARGET,
            "Internal hosts the server will reach by subdomain name",
            "Reaches hosts other than the one you picked. Make sure the whole domain is in scope.",
            "Tries subdomain names in the Host header to find internal hosts the server will reach."),
    INJECTION("inject", ScanGroup.SERVER, "Server-side injection", "Detect server-side injection", Unit.PARAM,
            "Pairs of values that differ only in escaping",
            "Can send about 1,000 requests for one param when its response times look promising.",
            "Sends pairs of values that differ only in escaping, then compares status codes and response times."),
    TRANSFORM("transform", ScanGroup.SERVER, "Input transformation", "input transformation", Unit.PARAM,
            "Whether the server decodes unusual encodings of a value", "",
            "Checks whether the server turns unusual encodings of a value back into plain text."),
    MUTATION("mutate", ScanGroup.SERVER, "Header smuggling mutations", "identify header smuggling mutations", Unit.API,
            "Odd ways to write a header that slip past the front end", "",
            "Looks for odd ways to write a header that slip past the front end and still reach the backend.");

    /** Scan dem theo cai gi: ca API, tung param, hay mot lan cho ca target. */
    public enum Unit { API, PARAM, TARGET }

    private static final class Warn {
        static final String POISON = "If this works, other users can be served a broken page until the cache expires. "
                + "Keep cache busters on and prefer a test environment.";
    }

    public final String id;
    public final ScanGroup group;
    public final String label;
    public final String originalName;
    public final Unit unit;
    /** Vai chu cho bang danh sach scan. */
    public final String brief;
    public final String warning;
    public final String description;

    ScanKind(String id, ScanGroup group, String label, String originalName, Unit unit, String brief, String warning, String description) {
        this.id = id;
        this.group = group;
        this.label = label;
        this.originalName = originalName;
        this.unit = unit;
        this.brief = brief;
        this.warning = warning;
        this.description = description;
    }

    public boolean guesses() { return group == ScanGroup.GUESS; }

    /** Bo scan thuong dung, theo thu tu chay. Nguoi dung doi duoc trong tab Settings. */
    public static final List<ScanKind> DEFAULTS = List.of(QUERY, HEADER, COOKIE, BODY, UNKEYED, FAT_GET, NORMALISED_PARAM);

    public static List<ScanKind> in(ScanGroup g) {
        return Arrays.stream(values()).filter(k -> k.group == g).toList();
    }

    public static ScanKind byId(String id) {
        return Arrays.stream(values()).filter(k -> k.id.equals(id)).findFirst().orElse(null);
    }
}
