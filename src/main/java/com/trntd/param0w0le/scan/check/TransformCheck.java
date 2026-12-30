package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Rand;

import java.util.LinkedHashMap;
import java.util.Map;

/** May chu co doi cac cach ma hoa la ve chu thuong khong. */
final class TransformCheck implements ParamCheck {

    @Override
    public ScanKind kind() { return ScanKind.TRANSFORM; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        String plain = Rand.text(8);
        Exchange shown = c.sendFresh(p.build(plain));
        if (!shown.resp().contains(plain)) return;

        String hidden = Rand.text(8);
        Map<String, Exchange> hits = new LinkedHashMap<>();
        for (int n = 2; n <= 4; n++) both(c, p, hidden, "overlong UTF-8", Encodings.overlong(hidden, n), hits);
        both(c, p, hidden, "out-of-range Unicode", Encodings.overflow(hidden), hits);
        both(c, p, hidden, "circled letters", Encodings.circled(hidden), hits);
        if (p.input().equals("cookie")) {
            one(c, p.build(Encodings.quotedOctal(hidden)), hidden, "quoted octal cookie", hits);
            Req quoted = p.build(Encodings.quotedChars(hidden));
            one(c, quoted.withHeader("Cookie", quoted.header("Cookie").replace(p.name() + "=\"", "$Version=1;" + p.name() + "=\"")),
                    hidden, "legacy quoted cookie", hits);
        }
        hits.forEach((name, e) -> c.report(c.draft(p.name(), p.input()).severity(Severity.LOW).marker(hidden)
                .title("Decodes " + name)
                .summary("The server turns this encoding back into plain text. It can carry characters past a filter that only checks for the plain form.")
                .good("Sent as " + name + ", the value came back as plain text")
                .evidence("Encoded value", e)
                .evidence("Plain value", shown)));
    }

    /** Thu dang tho va dang ma hoa phan tram. */
    private static void both(ScanContext c, InsertionPoint p, String hidden, String name, String payload, Map<String, Exchange> hits) {
        one(c, p.build(payload), hidden, name, hits);
        one(c, p.build(Encodings.percent(payload)), hidden, name, hits);
    }

    private static void one(ScanContext c, Req r, String hidden, String name, Map<String, Exchange> hits) {
        if (hits.containsKey(name)) return;
        Exchange e = c.sendFresh(r);
        if (e.resp().contains(hidden)) hits.put(name, e);
    }
}
