package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Evidence;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.findings.InputGroup;
import com.trntd.param0w0le.ui.kit.Shown;
import com.trntd.param0w0le.util.Text;

import java.io.IOException;
import java.io.Writer;
import java.time.LocalDate;
import java.util.List;

import static com.trntd.param0w0le.ui.findings.export.Html.text;

/** Bao cao mot file, mo bang trinh duyet. Khong co script, va chan luon viec tai bat ky thu gi tu ngoai. */
final class HtmlReport {

    private static final String STYLE = """
            body{font:15px/1.5 system-ui,sans-serif;max-width:980px;margin:32px auto;padding:0 20px;color:#25232d}
            table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:6px 10px;border-bottom:1px solid #dcd9e4;vertical-align:top}
            section{border-top:2px solid #dcd9e4;margin-top:32px}code,pre{font-family:Consolas,monospace;font-size:13px}
            pre{white-space:pre-wrap;overflow-wrap:anywhere;border:1px solid #dcd9e4;padding:10px;max-height:480px;overflow:auto}
            td,code{overflow-wrap:anywhere}mark{background:#ffd9e4}summary{cursor:pointer;padding:3px 0}
            .note{border-left:3px solid #b8325a;padding-left:10px;white-space:pre-wrap}.High{color:#b83214}.Medium{color:#8a5a00}.Low{color:#1c7465}
            @media print{pre{max-height:none}}
            """;

    private HtmlReport() { }

    static void write(Writer to, List<Finding> all, ScanEngine engine) throws IOException {
        List<InputGroup> groups = InputGroup.of(all);
        to.append("<!DOCTYPE html>\n<html lang=\"en\"><head><meta charset=\"utf-8\">")
                .append("<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'\">")
                .append("<title>ParaM0w0le findings</title><style>").append(STYLE).append("</style></head><body>\n<h1>Hidden inputs found</h1>\n<p>")
                .append(Text.plural(groups.size(), "input")).append(", ").append(Text.plural(all.size(), "find")).append(". Exported ")
                .append(LocalDate.now().toString()).append(".</p>\n<table><tr><th>Severity</th><th>Name</th><th>Input</th><th>Found on</th><th>Result</th></tr>\n");
        int n = 0;
        for (InputGroup g : groups) {
            Finding f = g.first();
            to.append("<tr><td>").append(severity(f)).append("</td><td><a href=\"#f").append(String.valueOf(++n)).append("\"><code>").append(text(f.name()))
                    .append("</code></a></td><td>").append(text(Text.capital(f.input()))).append("</td><td>")
                    .append(g.size() > 1 ? g.size() + " APIs" : text(f.api())).append("</td><td>").append(text(f.title()))
                    .append(g.allWrong() ? " (false positive)" : "").append("</td></tr>\n");
        }
        to.append("</table>\n");
        n = 0;
        for (InputGroup g : groups) section(to, g, ++n, engine);
        to.append("</body></html>\n");
    }

    private static String severity(Finding f) { return "<b class=\"" + f.severity().label + "\">" + f.severity().label + "</b>"; }

    private static void section(Writer to, InputGroup g, int n, ScanEngine engine) throws IOException {
        Finding f = g.first();
        to.append("<section id=\"f").append(String.valueOf(n)).append("\"><h2><code>").append(text(f.name())).append("</code></h2>\n<p>")
                .append(severity(f)).append(" ").append(text(f.title())).append(". ").append(text(Text.capital(f.input())))
                .append(", found by the ").append(text(f.kind().label)).append(" scan.</p>\n");
        for (Finding x : g.all()) one(to, x, Facts.url(engine, x));
        to.append("</section>\n");
    }

    private static void one(Writer to, Finding f, String url) throws IOException {
        to.append("<h3>").append(text(f.api())).append("</h3>\n<p><code>").append(text(url)).append("</code></p>\n");
        if (f.falsePositive()) to.append("<p><b>Marked as a false positive.</b></p>\n");
        if (!f.tag().note().isEmpty()) to.append("<p class=\"note\">").append(text(f.tag().note())).append("</p>\n");
        to.append("<p>").append(text(f.summary())).append("</p>\n");
        if (!f.checks().isEmpty()) {
            to.append("<p>How it was confirmed:</p><ul>");
            for (CheckNote c : f.checks()) to.append("<li>").append(text(c.text())).append(c.good() ? "" : " (not confirmed)").append("</li>");
            to.append("</ul>\n");
        }
        if (f.normal() != null) exchange(to, "Normal", f.normal(), f.marker());
        for (Evidence e : f.evidence()) exchange(to, e.label(), e.exchange(), f.marker());
    }

    private static void exchange(Writer to, String label, Exchange x, String marker) throws IOException {
        message(to, label + ": request", x.req().text(), marker);
        if (x.resp().ok()) message(to, label + ": response", x.resp().text(), marker);
        else to.append("<p>").append(text(label)).append(": the server didn't answer.</p>\n");
    }

    private static void message(Writer to, String label, String raw, String marker) throws IOException {
        to.append("<details><summary>").append(text(label)).append("</summary><pre>").append(Html.marked(Shown.text(raw), marker)).append("</pre></details>\n");
    }
}
