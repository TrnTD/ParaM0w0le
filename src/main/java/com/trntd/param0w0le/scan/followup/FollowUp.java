package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.diff.Confirmer;
import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.InsertionPoints;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.check.ParamChecks;
import com.trntd.param0w0le.scan.guess.InputType;
import com.trntd.param0w0le.scan.guess.Prober;
import com.trntd.param0w0le.settings.Options;

/** Viec lam sau khi tim thay mot input: tim hieu no lam gi, roi bao ket qua. */
public final class FollowUp {

    private final ScanContext c;
    private final Prober prober;
    private final Confirmer confirmer;
    private final SizeRuler ruler;

    public FollowUp(ScanContext c, Prober prober, Confirmer confirmer) {
        this.c = c;
        this.prober = prober;
        this.confirmer = confirmer;
        this.ruler = new SizeRuler(c);
    }

    public void run(FoundInput f) {
        Options o = c.options();
        InputType type = prober.type();
        Profile with = f.proof().with();
        Profile without = f.proof().without();
        boolean reflected = with.reflects(without);
        Finding.Draft d = c.draft(f.name(), type.label)
                .normal(f.failed().first())
                .marker(reflected ? o.text("canary") : "")
                .good(with.describeChange(without))
                .good("The difference stayed the same after " + with.size() + " tries")
                .evidence("With " + f.name(), f.worked().first());
        if (f.mutation() != null) d.good("Sent as the header variant '" + f.mutation().id + "'");

        boolean poisoned = false;
        if (o.on("try cache poison") && (type == InputType.HEADER || type == InputType.COOKIE)) {
            poisoned = new CachePoisonProbe(c, prober, f).run(f);
            if (!poisoned) d.bad("Couldn't get the value into a cached page");
        }

        ValueProbes.Outcome seen = new ValueProbes.Outcome(false, false, false);
        String marker = InsertionPoints.newMarker();
        Req marked = prober.names().buildWithValue(f.name(), marker);
        InsertionPoint value = InsertionPoints.marked(marked, marker, f.name(), type.label);
        if (o.on("probe identified params")) {
            seen = new ValueProbes(c, prober, confirmer).run(f, value, d);
            if (type != InputType.HEADER) ParamChecks.runAll(c, marked, value);
        }
        if (type == InputType.HEADER && o.on("probe header transformations")) ruler.run(f.name(), d);
        if (o.on("scan identified params")) startActiveScan(marked, marker, d);

        if (o.on("poison only") && !poisoned) return;
        if (!poisoned && CacheSigns.visible(f.worked().first().resp())) d.good("The response goes through a cache, so try cache poisoning by hand");
        boolean statusChanges = f.worked().first().resp().status() != f.failed().first().resp().status();
        boolean strong = seen.callback() || seen.trustsLocalhost();
        c.report(d.severity(strong ? Severity.HIGH : reflected || statusChanges ? Severity.MEDIUM : Severity.LOW)
                .title(title(with, without, reflected, statusChanges))
                .summary(summary(type, reflected, with, without)));
    }

    private static String title(Profile with, Profile without, boolean reflected, boolean statusChanges) {
        if (statusChanges) return "Changes the status code";
        if (reflected) return "Shows up in the response";
        return with.onlySlower(without) ? "Slows the response down" : "Changes the response";
    }

    private static String summary(InputType type, boolean reflected, Profile with, Profile without) {
        String start = "The API reads this " + type.label + " but never mentions it. ";
        return start + (reflected ? "Whatever you send comes back in the response." : with.describeChange(without));
    }

    private void startActiveScan(Req marked, String marker, Finding.Draft d) {
        int at = marked.text().indexOf(marker);
        if (at < 0) return;
        if (c.environment().activeScan(marked, at, at + marker.length())) d.good("Burp's active scan was started on this input");
        else c.warn("Burp's active scan needs Burp Suite Professional");
    }
}
