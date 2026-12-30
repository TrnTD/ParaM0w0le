package com.trntd.param0w0le.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.core.Annotations;
import burp.api.montoya.core.BurpSuiteEdition;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.scanner.audit.issues.AuditIssue;
import burp.api.montoya.scanner.audit.issues.AuditIssueConfidence;
import burp.api.montoya.scanner.audit.issues.AuditIssueSeverity;
import burp.api.montoya.sitemap.SiteMapFilter;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Evidence;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.List;
import java.util.function.IntFunction;

/** Dua ket qua vao site map cua Burp, va vao Organizer neu can. */
final class IssueReporter {

    private final MontoyaApi api;
    private final SettingsStore settings;
    private final IntFunction<ApiEntry> apis;
    private final boolean pro;

    IssueReporter(MontoyaApi api, SettingsStore settings, IntFunction<ApiEntry> apis) {
        this.api = api;
        this.settings = settings;
        this.apis = apis;
        this.pro = api.burpSuite().version().edition() != BurpSuiteEdition.COMMUNITY_EDITION;
    }

    void report(Finding f) {
        ApiEntry entry = apis.apply(f.apiId());
        if (entry == null) return;
        Options o = settings.forApi(entry, f.kind());
        List<HttpRequestResponse> proof = f.evidence().stream().map(Evidence::exchange)
                .filter(e -> e.resp().ok()).map(Messages::toBurp).toList();
        // ban Community khong co danh sach issue, nen dua vao Organizer de khong mat ket qua
        if (!pro || o.on("report to organizer")) {
            for (HttpRequestResponse p : proof) {
                api.organizer().sendToOrganizer(p.withAnnotations(Annotations.annotations(f.name() + ": " + f.title())));
            }
        }
        if (pro) api.siteMap().add(issue(f, entry, o, proof));
    }

    private AuditIssue issue(Finding f, ApiEntry entry, Options o, List<HttpRequestResponse> proof) {
        String title = "ParaM0w0le: " + f.title();
        if (o.on("name in issue")) title += ": " + f.name();
        String origin = entry.req().service().origin();
        if (o.on("flag new domains") && api.siteMap().issues(SiteMapFilter.prefixFilter(origin)).isEmpty()) title += " (new host)";
        StringBuilder detail = new StringBuilder("<p>" + html(f.summary()) + "</p><p>" + html(f.input()) + ": <b>" + html(f.name()) + "</b></p><ul>");
        for (CheckNote n : f.checks()) detail.append("<li>").append(html(n.text())).append("</li>");
        detail.append("</ul>");
        AuditIssueSeverity severity = switch (f.severity()) {
            case HIGH -> AuditIssueSeverity.HIGH;
            case MEDIUM -> AuditIssueSeverity.MEDIUM;
            case LOW -> AuditIssueSeverity.LOW;
            case INFO -> AuditIssueSeverity.INFORMATION;
        };
        return AuditIssue.auditIssue(title, detail.toString(), null, entry.req().url(), severity,
                AuditIssueConfidence.FIRM, null, null, severity, proof);
    }

    private static String html(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
}
