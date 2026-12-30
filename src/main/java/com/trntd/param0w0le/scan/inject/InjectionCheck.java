package com.trntd.param0w0le.scan.inject;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.check.PairTest;
import com.trntd.param0w0le.scan.check.ParamCheck;
import com.trntd.param0w0le.util.Rand;

import java.util.List;

/** Gui tung cap gia tri chi khac cach viet ky tu dac biet. Tra loi khac nhau nghia la may chu co hieu chung. */
public final class InjectionCheck implements ParamCheck {

    private record Pair(String name, String context, String left, String right) { }

    private static final String R = PairTest.RANDOM;

    private static final List<Pair> PAIRS = List.of(
            new Pair("escape sequence", "a string that supports \\u escapes", R + "\\u0061", R + "\\v0061"),
            new Pair("double quote", "a double-quoted string", R + "x\"\\yz", R + "x\\\"z"),
            new Pair("single quote", "a single-quoted string", R + "x'\\z", R + "x\\'z"),
            new Pair("doubled apostrophe", "an SQL string", R + "x''z", R + "x'z'z"),
            new Pair("XML entity", "XML", R + "&amp;", R + "&amx;"));

    @Override
    public ScanKind kind() { return ScanKind.INJECTION; }

    @Override
    public void check(ScanContext c, Req base, InsertionPoint p) {
        for (Pair x : PAIRS) {
            PairTest t = PairTest.run(c, p.build(Payload.encode(p, x.left)), p.build(Payload.encode(p, x.right)));
            if (!t.differs()) continue;
            if (firewall(c, base, x)) {
                c.debug("Ignored the " + x.name + " test on " + p.name() + ", a firewall reacts to it");
                continue;
            }
            c.report(c.draft(p.name(), p.input())
                    .severity(t.contentDiffers() ? Severity.HIGH : Severity.MEDIUM)
                    .title("Possible injection: " + x.name)
                    .summary("Two values that differ only in escaping get " + (t.contentDiffers() ? "different answers" : "different response times")
                            + ". The value may be placed inside " + x.context + ".")
                    .good(t.describe())
                    .good("The same values in a made-up param make no difference")
                    .evidence("First value", t.first())
                    .evidence("Second value", t.second()));
        }
    }

    /** Dat cung cap gia tri vao param khong ton tai. Van khac nhau thi do la tuong lua. */
    private static boolean firewall(ScanContext c, Req base, Pair x) {
        InsertionPoint fake = new InsertionPoint("fake", "query param", "", v -> base.appendQuery(Rand.token() + "=" + v));
        return PairTest.run(c, fake.build(Payload.encode(fake, x.left)), fake.build(Payload.encode(fake, x.right))).differs();
    }
}
