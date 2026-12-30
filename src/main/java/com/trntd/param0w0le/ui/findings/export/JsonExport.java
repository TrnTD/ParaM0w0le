package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Evidence;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.util.Json;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Du lieu day du cho cong cu khac doc, kem moi request va response lam bang chung. */
final class JsonExport {

    private JsonExport() { }

    static void write(Writer to, List<Finding> all, ScanEngine engine) throws IOException {
        to.append("{\"tool\":\"ParaM0w0le\",\"findings\":[");
        String sep = "\n";
        for (Finding f : all) {
            to.append(sep).append(Json.write(one(f, engine)));
            sep = ",\n";
        }
        to.append("\n]}\n");
    }

    private static Json.Node one(Finding f, ScanEngine engine) {
        Map<String, Json.Node> m = new LinkedHashMap<>();
        m.put("severity", Json.text(f.severity().label));
        m.put("name", Json.text(f.name()));
        m.put("input", Json.text(f.input()));
        m.put("api", Json.text(f.api()));
        m.put("url", Json.text(Facts.url(engine, f)));
        m.put("scan", Json.text(f.kind().label));
        m.put("title", Json.text(f.title()));
        m.put("summary", Json.text(f.summary()));
        m.put("highlight", f.tag().mark() == Mark.NONE ? raw("null") : Json.text(f.tag().mark().label));
        m.put("note", Json.text(f.tag().note()));
        m.put("falsePositive", raw(String.valueOf(f.falsePositive())));
        m.put("marker", Json.text(f.marker()));
        List<Json.Node> checks = new ArrayList<>();
        for (CheckNote c : f.checks()) checks.add(new Json.Obj(ordered("text", Json.text(c.text()), "confirmed", raw(String.valueOf(c.good())))));
        m.put("checks", new Json.Arr(checks));
        if (f.normal() != null) m.put("normal", exchange(f.normal(), null));
        m.put("evidence", new Json.Arr(f.evidence().stream().map(e -> exchange(e.exchange(), e)).toList()));
        return new Json.Obj(m);
    }

    private static Json.Node exchange(Exchange x, Evidence e) {
        Map<String, Json.Node> m = new LinkedHashMap<>();
        if (e != null) m.put("label", Json.text(e.label()));
        m.put("url", Json.text(x.req().url()));
        message(m, "request", x.req().text());
        if (x.resp().ok()) {
            m.put("status", raw(String.valueOf(x.resp().status())));
            m.put("milliseconds", raw(String.valueOf(Math.round(x.resp().millis()))));
            message(m, "response", x.resp().text());
        }
        return new Json.Obj(m);
    }

    /** Noi dung nhi phan khong viet thanh chu duoc, khi do ghi base64 de khong mat byte nao. */
    private static void message(Map<String, Json.Node> into, String name, String raw) {
        byte[] bytes = raw.getBytes(StandardCharsets.ISO_8859_1);
        String text = new String(bytes, StandardCharsets.UTF_8);
        boolean exact = java.util.Arrays.equals(text.getBytes(StandardCharsets.UTF_8), bytes);
        into.put(exact ? name : name + "Base64", Json.text(exact ? text : Base64.getEncoder().encodeToString(bytes)));
    }

    private static Map<String, Json.Node> ordered(String a, Json.Node x, String b, Json.Node y) {
        Map<String, Json.Node> m = new LinkedHashMap<>();
        m.put(a, x);
        m.put(b, y);
        return m;
    }

    private static Json.Node raw(String literal) { return new Json.Lit(literal, -1, -1); }
}
