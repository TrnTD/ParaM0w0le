package com.trntd.param0w0le.settings.catalog;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.trntd.param0w0le.model.ScanKind.*;

/** Cai dat cua cac scan kiem tra loi. */
final class CheckSettings {

    private CheckSettings() { }

    private static final Set<ScanKind> PER_PARAM = EnumSet.of(UNKEYED, FAT_GET, NORMALISED_PARAM, RAILS, INJECTION, TRANSFORM);
    private static final Set<ScanKind> HOSTS = EnumSet.of(SSRF, SSRF_EXPLOIT);
    private static final Set<ScanKind> BUSTED = EnumSet.of(QUERY, HEADER, COOKIE, BODY, UNKEYED, FAT_GET,
            NORMALISED_PARAM, RAILS, PORT, TRANSFORM, MUTATION);

    private static final SettingGroup PARAMS = SettingGroup.of("Params to check", PER_PARAM,
            Setting.of("params: query", "Query params", true, "Params already in the URL.").chip("Query params"),
            Setting.of("params: body", "Body params", true, "Params already in the body.").chip("Body params"),
            Setting.of("params: cookie", "Cookies", false, "Cookies already in the request.").chip("Cookies"),
            Setting.of("params: rest", "Path segments", false, "The last part of the path, such as an id.").chip("Path segments"),
            Setting.of("params: xff", "X-Forwarded-For", false, "Checks this header as if it were a param.").chip("X-Forwarded-For"),
            Setting.of("params: dummy", "Add an extra param", false, "Lets the scan run on requests that have no params.").chip("Extra param"),
            Setting.of("dummy param name", "Name of the extra param", "utm_campaign", "Used only when the extra param is on."),
            Setting.of("params: scheme", ":scheme", false, "HTTP/2 only.").chip(":scheme"),
            Setting.of("params: scheme-host", "Host inside :scheme", false, "HTTP/2 only. Adds a made-up host and checks it.").chip("Host inside :scheme"),
            Setting.of("params: scheme-path", "Path inside :scheme", false, "HTTP/2 only. Adds a made-up path and checks it.").chip("Path inside :scheme"));

    private static final SettingGroup INTERNAL = SettingGroup.of("Internal hosts", HOSTS,
            Setting.of("overlong-detection", "Use overlong DNS names", true, "Compares a name DNS can't accept with one it can.").only(SSRF),
            Setting.of("auto-scan for proxyable destinations", "Look for internal hosts right away", true, "As soon as routing is confirmed.").only(SSRF),
            Setting.of("mining: filter 500s", "Ignore 5xx answers", true, "Hosts that only return server errors."),
            Setting.of("subdomains-builtin", "Built-in subdomain list", true, "Common names such as jenkins."),
            Setting.of("subdomains-generic", "Your subdomain list", "", "One name per line."),
            Setting.of("subdomains-specific", "List for each domain", "", "A path with $domain in it."),
            Setting.of("external subdomain lookup", "Look up subdomains online", false, "Sends the domain name to ip.thc.org."),
            Setting.of("deep-scan", "Try the whole list", false, "Doesn't stop after about 100 names."),
            Setting.of("inherit request path", "Keep the request path", false, "Uses the path of the API instead of /."));

    private static final SettingGroup BUSTERS = SettingGroup.of("Cache busters", BUSTED,
            Setting.of("include query-param in cachebusters", "Unique query param", true, "Makes a page nobody else will be served."),
            Setting.of("include origin in cachebusters", "Unique Origin header", true, "When the cache ignores the query string."),
            Setting.of("include via in cachebusters", "Unique Via header", true, "When the cache ignores the query string."),
            Setting.of("include path in cachebusters", "Unique path", false, "Can break routing on some servers."),
            Setting.of("misc header cachebusters", "Unique Accept and User-Agent", false, "Also changes Accept-Encoding."),
            Setting.of("custom header cachebuster", "Your own header", "", "Another header to make unique."));

    static List<SettingGroup> groups() { return List.of(PARAMS, INTERNAL, BUSTERS); }
}
