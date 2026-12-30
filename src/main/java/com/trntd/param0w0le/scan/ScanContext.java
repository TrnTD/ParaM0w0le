package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.engine.Sender;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanRun;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.settings.Options;

import java.util.function.Consumer;

/** Moi thu mot scan can de lam viec voi mot API. */
public final class ScanContext {

    private final ApiEntry api;
    private final ScanJob job;
    private final ScanRun run;
    private final Options options;
    private final Sender sender;
    private final Memory memory;
    private final Environment environment;
    private final EventLog log;
    private final Consumer<Finding.Draft> reporter;
    private final CacheBuster buster;

    public ScanContext(ApiEntry api, ScanJob job, ScanRun run, Options options, Sender sender, Memory memory,
                       Environment environment, EventLog log, Consumer<Finding.Draft> reporter) {
        this.api = api;
        this.job = job;
        this.run = run;
        this.options = options;
        this.sender = sender;
        this.memory = memory;
        this.environment = environment;
        this.log = log;
        this.reporter = reporter;
        this.buster = new CacheBuster(options);
    }

    public ApiEntry api() { return api; }
    public ScanJob job() { return job; }
    public Options options() { return options; }
    public Sender sender() { return sender; }
    public Memory memory() { return memory; }
    public Environment environment() { return environment; }
    public Req base() { return api.req(); }
    /** Request va tra loi goc cua API. */
    public Exchange original() { return new Exchange(api.req(), api.resp()); }

    public Exchange send(Req r) { return sender.send(r); }

    /** Gui kem dau hieu tranh cache rieng. */
    public Exchange sendFresh(Req r) { return sender.send(buster.apply(r)); }

    public CacheBuster buster() { return buster; }

    public Finding.Draft draft(String name, String input) { return Finding.draft(job.kind(), name, input).normal(original()); }

    public void report(Finding.Draft d) { reporter.accept(d); }

    public void info(String text) { say(LogLevel.INFO, text); }
    public void debug(String text) { say(LogLevel.DEBUG, text); }
    public void warn(String text) { say(LogLevel.WARNING, text); }

    private void say(LogLevel level, String text) { log.add(level, run, text, 0); }
}
