package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.handler.ResponseReceivedAction;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.CacheBuster;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.util.Rand;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Nghe luu luong khac cua Burp: them dau hieu tranh cache, hoc tu, tu scan khi duyet web. */
final class TrafficWatcher implements HttpHandler {

    private static final String RANDOM = "$randomplz";

    private final SettingsStore settings;
    private final Launcher launcher;
    private final Memory memory;
    private final Unpacker unpacker;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ParaM0w0le traffic");
        t.setDaemon(true);
        return t;
    });

    TrafficWatcher(SettingsStore settings, Launcher launcher, Memory memory, Unpacker unpacker) {
        this.settings = settings;
        this.launcher = launcher;
        this.memory = memory;
        this.unpacker = unpacker;
    }

    void close() { worker.shutdownNow(); }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent r) {
        if (r.toolSource().isFromTool(ToolType.EXTENSIONS)) return RequestToBeSentAction.continueWith(r);
        boolean random = r.contains(RANDOM, true);
        String token = settings.on("Add dynamic cachebuster") ? Rand.token() : settings.on("Add 'fcbz' cachebuster") ? "fcbz" : null;
        if (!random && token == null) return RequestToBeSentAction.continueWith(r);
        Req q = Messages.req(r);
        if (random) {
            Req filled = Req.parse(q.service(), q.text().replace(RANDOM, Rand.text(10)));
            q = filled.withBody(filled.body());
        }
        if (token != null) q = new CacheBuster(settings).apply(q, token);
        return RequestToBeSentAction.continueWith(Messages.toBurp(q));
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived r) {
        if (r.toolSource().isFromTool(ToolType.PROXY)) {
            boolean learn = settings.on("learn observed words");
            Set<ScanKind> kinds = r.initiatingRequest().isInScope() ? kinds() : Set.of();
            if (learn || !kinds.isEmpty()) {
                var request = r.initiatingRequest().copyToTempFile();
                var response = r.copyToTempFile();
                worker.execute(() -> {
                    if (learn) memory.learn(unpacker.read(response, 0));
                    if (!kinds.isEmpty()) launcher.scan(request, response, kinds);
                });
            }
        }
        return ResponseReceivedAction.continueWith(r);
    }

    private Set<ScanKind> kinds() {
        Set<ScanKind> out = new LinkedHashSet<>();
        if (settings.on("live scan")) out.addAll(settings.usualScans());
        if (settings.on("enable auto-mine")) {
            if (settings.on("auto-mine params")) out.addAll(List.of(ScanKind.QUERY, ScanKind.BODY));
            if (settings.on("auto-mine headers")) out.add(ScanKind.HEADER);
            if (settings.on("auto-mine cookies")) out.add(ScanKind.COOKIE);
        }
        return out;
    }
}
