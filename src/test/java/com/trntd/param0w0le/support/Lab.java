package com.trntd.param0w0le.support;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.net.Transport;
import com.trntd.param0w0le.scan.Environment;
import com.trntd.param0w0le.settings.SettingsStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Dung engine that voi trang web gia, danh sach tu nho cho nhanh. */
public final class Lab {

    public static final Service SHOP = new Service("www.shop.test", 443, true);

    public final SettingsStore settings = new SettingsStore();
    public final EventLog log = new EventLog();
    public final ScanEngine engine;

    public Lab(Transport site) {
        engine = new ScanEngine(settings, site, Environment.NONE, log);
        settings.set(null, "max requests per second", 0);
        settings.set(null, "quantitative diff keys", "");
    }

    public Lab words(String... words) {
        try {
            Path f = Files.createTempFile("words", ".txt");
            f.toFile().deleteOnExit();
            Files.write(f, List.of(words));
            settings.set(null, "use basic wordlist", false);
            settings.set(null, "use custom wordlist", true);
            settings.set(null, "custom wordlist path", f.toString());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return this;
    }

    public Lab set(String key, Object v) {
        settings.set(null, key, v);
        return this;
    }

    public static Req get(String target, String... headers) {
        StringBuilder sb = new StringBuilder("GET " + target + " HTTP/1.1\r\nHost: www.shop.test\r\nUser-Agent: test\r\n");
        for (String h : headers) sb.append(h).append("\r\n");
        return Req.parse(SHOP, sb.append("\r\n").toString());
    }

    public static Req post(String target, String type, String body) {
        return get(target).withMethod("POST").withHeader("Content-Type", type).withBody(body);
    }

    public List<Finding> run(Req r, ScanKind... kinds) { return run(new Exchange(r, Resp.none()), kinds); }

    public List<Finding> run(Exchange x, ScanKind... kinds) {
        engine.add(List.of(x), List.of(kinds));
        engine.start();
        await();
        return engine.findings().all();
    }

    public void await() {
        long end = System.nanoTime() + 60_000_000_000L;
        while (engine.running() || engine.activeThreads() > 0) {
            if (System.nanoTime() > end) throw new AssertionError("Scan took too long: " + dump());
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
        engine.apis().forEach(a -> a.jobs().forEach(j -> {
            if (j.state() == JobState.FAILED) throw new AssertionError("Scan failed: " + dump());
        }));
    }

    public String dump() {
        StringBuilder sb = new StringBuilder();
        log.snapshot().forEach(e -> sb.append('\n').append(e.level()).append(' ').append(e.api()).append(": ").append(e.text()));
        return sb.toString();
    }
}
