package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.findings.InputGroup;
import com.trntd.param0w0le.ui.findings.compare.Comparison;
import com.trntd.param0w0le.ui.findings.compare.LineDiff;
import com.trntd.param0w0le.ui.kit.Shown;
import com.trntd.param0w0le.util.Text;

import java.util.Collection;
import java.util.List;

/** Doan bao cao Markdown de dan vao ticket. Tinh phan khac nhau nen goi ngoai luong giao dien. */
public final class ReportText {

    private static final int MAX_REQUEST = 6_000;
    private static final int MAX_LINES = 60;
    private static final int MAX_LINE = 400;

    private ReportText() { }

    public static String of(Collection<Finding> finds, ScanEngine engine) {
        StringBuilder sb = new StringBuilder();
        for (InputGroup g : InputGroup.of(finds)) {
            if (!sb.isEmpty()) sb.append('\n');
            one(sb, g, engine);
        }
        return sb.toString();
    }

    private static void one(StringBuilder sb, InputGroup g, ScanEngine engine) {
        Finding f = g.first();
        sb.append("## ").append(Markdown.code(f.name())).append(": ").append(Markdown.plain(f.title())).append("\n\n");
        sb.append("- Severity: ").append(f.severity().label).append('\n');
        sb.append("- Input: ").append(Markdown.plain(f.input())).append('\n');
        if (g.size() == 1) sb.append("- Found on: ").append(where(f, engine)).append('\n');
        else sb.append("- Found on ").append(g.size()).append(" APIs:\n");
        if (g.size() > 1) for (Finding x : g.all()) sb.append("  - ").append(where(x, engine)).append('\n');
        if (g.allWrong()) sb.append("- Marked as a false positive\n");
        if (!g.note().isEmpty()) sb.append("- Note: ").append(Markdown.plain(g.note())).append('\n');
        sb.append('\n').append(Markdown.plain(f.summary())).append("\n");
        if (!f.checks().isEmpty()) {
            sb.append("\nHow it was confirmed:\n\n");
            for (CheckNote c : f.checks()) sb.append("- ").append(Markdown.plain(c.text())).append(c.good() ? "" : " (not confirmed)").append('\n');
        }
        Exchange x = Facts.main(f);
        if (x == null) return;
        String request = Shown.text(x.req().text());
        sb.append("\nRequest:\n\n").append(Markdown.block("http", Text.cut(request, MAX_REQUEST) + (request.length() > MAX_REQUEST ? "\n[cut]" : "")));
        if (f.normal() != null) changes(sb, f.normal(), x);
    }

    private static String where(Finding f, ScanEngine engine) {
        String method = f.api().substring(0, Math.max(0, f.api().indexOf(' ')));
        return Markdown.code((method + " " + Facts.url(engine, f)).strip());
    }

    private static void changes(StringBuilder sb, Exchange normal, Exchange x) {
        List<LineDiff.Line> all = Comparison.of(normal, x).lines();
        if (all.isEmpty()) return;
        StringBuilder diff = new StringBuilder();
        all.stream().limit(MAX_LINES).forEach(l -> diff.append(l.mark()).append(' ').append(Text.cut(l.text(), MAX_LINE)).append('\n'));
        if (all.size() > MAX_LINES) diff.append("[cut]\n");
        sb.append("\nWhat changes in the response:\n\n").append(Markdown.block("diff", diff.toString()));
    }
}
