package com.trntd.param0w0le.save;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;

import java.util.ArrayList;
import java.util.List;

/** Doi mot API ra chu va nguoc lai. Request goc nam rieng, o dang ban tin cua Burp. */
final class ApiCodec {

    static final String UNFINISHED = "Burp closed before this was finished. Press Resume to scan it again.";

    private ApiCodec() { }

    static String write(ApiEntry a, String sameKey) {
        List<Fields> jobs = new ArrayList<>();
        for (ScanJob j : a.jobs()) {
            jobs.add(new Fields().put("kind", j.kind().id).put("state", j.state().name()).put("reason", j.reason())
                    .put("total", j.total()).put("tested", j.tested()).put("requests", j.requests()).put("found", j.found()));
        }
        return new Fields().put("key", sameKey).put("paused", a.paused()).put("hold", a.holdReason()).put("allowed", a.allowed()).put(a.tag())
                .put("jobs", jobs).put("own", own(a)).toString();
    }

    private static List<Fields> own(ApiEntry a) {
        List<Fields> out = new ArrayList<>();
        a.own().all().forEach((k, m) -> m.forEach((key, v) -> out.add(new Fields().put("kind", k.id).put("key", key).put("value", v))));
        return out;
    }

    static String sameKey(Fields f) { return f.string("key"); }

    static ApiEntry read(int id, Fields f, Exchange base) {
        ApiEntry a = new ApiEntry(id, base);
        f.into(a.tag());
        for (Fields j : f.list("jobs")) {
            ScanKind kind = ScanKind.byId(j.string("kind"));
            // scan khong con trong ban nay thi bo qua
            if (kind == null) continue;
            JobState state = JobState.valueOf(j.string("state"));
            a.put(state.over() ? ScanJob.saved(kind, state, j.string("reason"), j.big("total"), j.big("tested"), j.big("requests"), j.whole("found"))
                    : state == JobState.READY ? ScanJob.ready(kind) : new ScanJob(kind));
        }
        for (Fields o : f.list("own")) {
            ScanKind kind = ScanKind.byId(o.string("kind"));
            if (kind != null && SettingsCatalog.has(o.string("key"))) a.own().put(kind, o.string("key"), SettingsCatalog.get(o.string("key")).clean(o.string("value")));
        }
        a.allowed(f.flag("allowed"));
        // khong bao gio tu gui request ngay khi mo Burp
        if (!f.string("hold").isEmpty()) a.hold(f.string("hold"));
        else if (f.flag("paused")) a.paused(true);
        else if (a.active()) a.hold(UNFINISHED);
        return a;
    }
}
