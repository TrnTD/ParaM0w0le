package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.diff.Confirmer;
import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.guess.InputType;
import com.trntd.param0w0le.scan.guess.Prober;
import com.trntd.param0w0le.util.Rand;

/** Thu vai gia tri dac biet de biet may chu lam gi voi input vua tim thay. */
final class ValueProbes {

    /** Ky tu U+2424 viet duoi dang 3 byte UTF-8. */
    private static final String NEWLINE_SYMBOL = "\u00e2\u0090\u00a4";
    private static final long CALLBACK_WAIT_MS = 1_000;

    private final ScanContext c;
    private final Prober prober;
    private final Confirmer confirmer;

    ValueProbes(ScanContext c, Prober prober, Confirmer confirmer) {
        this.c = c;
        this.prober = prober;
        this.confirmer = confirmer;
    }

    /** Ket qua anh huong toi muc do nghiem trong. */
    record Outcome(boolean callback, boolean freshOnly, boolean trustsLocalhost) { }

    Outcome run(FoundInput f, InsertionPoint value, Finding.Draft d) {
        if (prober.type() == InputType.HEADER && turns(value, "%61", "a")) d.good("The server URL-decodes the value");
        if (turns(value, "\\\\", "\\")) d.good("The server removes backslashes");
        if (turns(value, NEWLINE_SYMBOL, "\n")) d.good("The server turns the symbol U+2424 into a line break");
        if (turns(value, NEWLINE_SYMBOL, "$")) d.good("The server cuts Unicode characters down to one byte");
        boolean callback = callsBack(value);
        if (callback) d.good("The server contacted the address in the value");
        boolean freshOnly = freshOnly(f.name());
        if (freshOnly) d.good("Only a new value changes the response, so the cache may include this input in its key");
        boolean local = trustsLocalhost(f.name());
        if (local) d.good("127.0.0.1 is treated differently from other IP addresses");
        return new Outcome(callback, freshOnly, local);
    }

    /** Gui "send" giua hai dau moc, xem response co tra ve "expect" o dung cho do khong. */
    private boolean turns(InsertionPoint value, String send, String expect) {
        String left = Rand.token();
        String right = Rand.token();
        return c.sendFresh(value.build(left + send + right)).resp().contains(left + expect + right);
    }

    private boolean callsBack(InsertionPoint value) {
        String address = c.environment().callbackAddress();
        if (address == null) return false;
        c.sendFresh(value.build(address));
        c.sender().pause(CALLBACK_WAIT_MS);
        return c.environment().calledBack(address);
    }

    private boolean freshOnly(String name) {
        Profile fresh = prober.value(name, "%r").copy().add(prober.value(name, "%r")).add(prober.value(name, "%r"));
        prober.value(name, "static");
        prober.value(name, "static");
        return confirmer.confirm(fresh, () -> prober.value(name, "static"), () -> prober.value(name, "%r")) != null;
    }

    private boolean trustsLocalhost(String name) {
        Profile outside = prober.value(name, "52.12.1.1").copy().add(prober.value(name, "52.12.1.2"));
        return confirmer.confirm(outside, () -> prober.value(name, "127.0.0.1"), () -> prober.value(name, "52.12.1.3")) != null;
    }
}
