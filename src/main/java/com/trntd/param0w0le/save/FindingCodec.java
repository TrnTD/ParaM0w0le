package com.trntd.param0w0le.save;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Evidence;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Doi mot ket qua ra chu va nguoc lai. Bang chung nam rieng, o dang ban tin cua Burp. */
final class FindingCodec {

    private FindingCodec() { }

    static String write(Finding f) {
        List<Fields> checks = new ArrayList<>();
        for (CheckNote c : f.checks()) checks.add(new Fields().put("text", c.text()).put("good", c.good()));
        List<Fields> labels = new ArrayList<>();
        for (Evidence e : f.evidence()) labels.add(new Fields().put("label", e.label()));
        return new Fields().put("api", f.apiId()).put("kind", f.kind().id).put("name", f.name()).put("input", f.input())
                .put("severity", f.severity().name()).put("title", f.title()).put("summary", f.summary()).put("marker", f.marker())
                .put("wrong", f.falsePositive()).put(f.tag()).put("checks", checks).put("evidence", labels).toString();
    }

    /** Null neu API cua no khong con. exchanges tra ve ban tin theo duoi cua khoa. */
    static Finding read(int id, Fields f, Function<Integer, ApiEntry> apis, Function<String, Exchange> exchanges) {
        ApiEntry api = apis.apply(f.whole("api"));
        ScanKind kind = ScanKind.byId(f.string("kind"));
        if (api == null || kind == null) return null;
        Finding.Draft d = Finding.draft(kind, f.string("name"), f.string("input")).severity(Severity.valueOf(f.string("severity")))
                .title(f.string("title")).summary(f.string("summary")).marker(f.string("marker")).normal(exchanges.apply(NORMAL));
        for (Fields c : f.list("checks")) {
            if (c.flag("good")) d.good(c.string("text")); else d.bad(c.string("text"));
        }
        List<Fields> labels = f.list("evidence");
        for (int i = 0; i < labels.size(); i++) d.evidence(labels.get(i).string("label"), exchanges.apply(proof(i)));
        Finding made = d.finish(id, api);
        made.falsePositive(f.flag("wrong"));
        f.into(made.tag());
        return made;
    }

    static final String NORMAL = "normal";

    static String proof(int i) { return "proof" + i; }
}
