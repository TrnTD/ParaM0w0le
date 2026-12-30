package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.ScanRun;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Transport;
import com.trntd.param0w0le.scan.Environment;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.Scans;
import com.trntd.param0w0le.scan.ssrf.HostNames;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.util.Text;

import java.util.function.Consumer;

/** Chay dung mot scan tren mot API: kiem tra dieu kien, chay, ghi lai ket cuc. */
final class JobRunner {

    private final SettingsStore settings;
    private final Transport transport;
    private final Environment environment;
    private final EventLog log;
    private final RequestLog requests;
    private final RateLimiter limiter;
    private final Gate gate;
    private final Memory memory;
    private final FindingStore findings;
    private final Consumer<Finding> onFinding;

    JobRunner(SettingsStore settings, Transport transport, Environment environment, EventLog log, RequestLog requests,
              RateLimiter limiter, Gate gate, Memory memory, FindingStore findings, Consumer<Finding> onFinding) {
        this.settings = settings;
        this.transport = transport;
        this.environment = environment;
        this.log = log;
        this.requests = requests;
        this.limiter = limiter;
        this.gate = gate;
        this.memory = memory;
        this.findings = findings;
        this.onFinding = onFinding;
    }

    void run(ApiEntry api, ScanJob job) {
        ScanKind kind = job.kind();
        Options o = settings.forApi(api, kind);
        ScanRun run = new ScanRun(api, job);
        Sender sender = new Sender(transport, limiter, gate, api, job, o, requests,
                rate -> say(LogLevel.WARNING, run, "The server is overloaded, slowing down to " + Text.plural(rate, "request") + " per second"));
        String claim = null;
        try {
            if (!api.resp().ok()) {
                Req asked = api.req();
                api.answered(asked, sender.send(asked));
                if (job.cancelled()) throw new StoppedException();
            }
            if (!api.resp().ok()) {
                String within = sender.longestWait() > 0 ? " within " + Text.plural((int) (sender.longestWait() / 1_000), "second") : "";
                job.finish(JobState.FAILED, "No answer from the server" + within);
                say(LogLevel.ERROR, run, kind.label + ": no answer from the server" + within);
                return;
            }
            String why = problem(api, kind, o, job.isCheck());
            if (why.isEmpty() && !job.isCheck() && kind.unit == ScanKind.Unit.TARGET) {
                claim = kind.id + "|" + HostNames.registrable(host(api));
                if (!memory.claimTarget(claim)) {
                    claim = null;
                    why = "Runs once per target";
                }
            }
            if (!why.isEmpty()) {
                job.finish(JobState.SKIPPED, why);
                say(LogLevel.DEBUG, run, "Skipped " + kind.label + ": " + why);
                return;
            }
            // cac scan khac tu ghi dong bat dau, kem so ten hoac so param
            if (!kind.guesses() && kind.unit != ScanKind.Unit.PARAM) say(LogLevel.INFO, run, "Started " + kind.label);
            Scans.create(kind).run(new ScanContext(api, job, run, o, sender, memory, environment, log, d -> report(api, job, run, o, d)));
            job.finish(JobState.DONE, "");
            if (job.isCheck() && job.found() == 0) say(LogLevel.WARNING, run, job.checkName() + " didn't show up this time");
            say(LogLevel.INFO, run, "Finished " + kind.label + ": " + Text.plural(job.requests(), "request") + ", " + job.found() + " found");
        } catch (StoppedException e) {
            if (claim != null) memory.releaseTarget(claim);
            job.finish(JobState.STOPPED, "Stopped");
            say(LogLevel.INFO, run, "Stopped " + kind.label + " after " + Text.plural(job.requests(), "request"));
        } catch (RuntimeException | StackOverflowError | OutOfMemoryError e) {
            if (claim != null) memory.releaseTarget(claim);
            job.finish(JobState.FAILED, "Something went wrong, see the log");
            say(LogLevel.ERROR, run, kind.label + " failed: " + e);
        } finally {
            run.end();
        }
    }

    /** Ket qua da xoa, da danh dau bao dong gia, hay chi la khong co tra loi thi khong tinh. */
    private boolean hostHasFind(ApiEntry api) {
        return findings.all().stream().anyMatch(f -> !f.falsePositive() && !f.noAnswer() && f.host().equals(host(api)));
    }

    private static String host(ApiEntry api) { return api.req().service().host(); }

    private String problem(ApiEntry api, ScanKind kind, Options o, boolean recheck) {
        if (recheck) return "";
        if (o.on("skip vulnerable hosts") && hostHasFind(api)) return "Something was already found on this host";
        String filter = ApiFilter.responseProblem(api.resp(), o);
        if (!filter.isEmpty()) return filter;
        boolean poisons = kind == ScanKind.HEADER || kind == ScanKind.COOKIE;
        if (poisons && o.on("skip uncacheable") && ApiFilter.uncacheable(api.resp())) return "The response can't be cached";
        return Scans.whyNot(kind, api, o);
    }

    private void report(ApiEntry api, ScanJob job, ScanRun run, Options o, Finding.Draft d) {
        if (!job.isCheck() && o.on("skip flagged hosts") && hostHasFind(api)) {
            say(LogLevel.DEBUG, run, "Not reported, this host already has a find: " + d.name());
            return;
        }
        Finding f = d.finish(findings.nextId(), api);
        run.found(f.name());
        if (!findings.add(f)) {
            job.addFound(f);
            if (job.isCheck()) say(LogLevel.INFO, run, f.name() + " is still there");
            return;
        }
        job.addFound(f);
        String level = f.severity() == Severity.INFO ? "" : " (" + f.severity().label.toLowerCase() + ")";
        log.add(LogLevel.FOUND, run, f.name() + ": " + f.title() + level, f.id());
        onFinding.accept(f);
    }

    private void say(LogLevel level, ScanRun run, String text) { log.add(level, run, text, 0); }
}
