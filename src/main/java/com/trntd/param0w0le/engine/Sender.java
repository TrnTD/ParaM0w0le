package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Transport;
import com.trntd.param0w0le.settings.Options;

import java.util.function.IntConsumer;

/** Gui request thay cho mot scan: cho luot, dem so luong, ton trong tam dung va dung. */
public final class Sender {

    private static final int TRIES = 3;

    private final Transport transport;
    private final RateLimiter limiter;
    private final Gate gate;
    private final ApiEntry api;
    private final ScanJob job;
    private final Options options;
    private final RequestLog requests;
    private final IntConsumer onSlow;

    public Sender(Transport transport, RateLimiter limiter, Gate gate, ApiEntry api, ScanJob job,
                  Options options, RequestLog requests, IntConsumer onSlow) {
        this.transport = transport;
        this.limiter = limiter;
        this.gate = gate;
        this.api = api;
        this.job = job;
        this.options = options;
        this.requests = requests;
        this.onSlow = onSlow;
    }

    public Exchange send(Req req) { return send(req, false); }

    /** Thu lai vai lan khi khong co tra loi. Het luot thi tra ve response rong. */
    public Exchange send(Req req, boolean forceHttp1) {
        long wait = longestWait();
        Exchange e = null;
        for (int i = 0; i < TRIES; i++) {
            long start = System.nanoTime();
            e = once(req, forceHttp1, wait);
            if (e.resp().ok()) return e;
            // da cho het gio thi chi thu them mot lan, khong thi mot request treo mat ca nua phut
            if (i > 0 && wait > 0 && (System.nanoTime() - start) / 1_000_000 >= wait) return e;
        }
        return e;
    }

    /** Gui dung mot lan, cho nhieu nhat waitMillis. 0: khong tu gioi han. */
    public Exchange once(Req req, boolean forceHttp1, long waitMillis) {
        turn();
        Exchange e = transport.send(req, forceHttp1, waitMillis);
        requests.add(api, job.kind(), e);
        gate.check(api, job);
        watch(e);
        return e;
    }

    /** Thoi gian cho lau nhat cho mot request, tinh bang ms. 0: theo Burp. */
    public long longestWait() { return options.number("response timeout") * 1_000L; }

    public Exchange[] sendTogether(Req a, Req b) {
        turn();
        turn();
        Exchange[] both = transport.sendTogether(a, b);
        for (Exchange e : both) requests.add(api, job.kind(), e);
        gate.check(api, job);
        watch(both[0]);
        watch(both[1]);
        return both;
    }

    public void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StoppedException();
        }
        gate.check(api, job);
    }

    private void turn() {
        gate.check(api, job);
        int delay = options.number("per-thread throttle");
        try {
            if (delay > 0) Thread.sleep(delay);
            limiter.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StoppedException();
        }
        gate.check(api, job);
        job.addRequest();
    }

    private void watch(Exchange e) {
        int s = e.resp().status();
        // API von da tra 503 thi khong phai dau hieu qua tai
        if ((s == 429 || s == 503) && s != api.resp().status()) {
            int now = limiter.slowDown();
            if (now > 0) onSlow.accept(now);
        }
    }
}
