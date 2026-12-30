package com.trntd.param0w0le.burp;

import burp.api.montoya.http.Http;
import burp.api.montoya.http.HttpMode;
import burp.api.montoya.http.RequestOptions;
import burp.api.montoya.http.message.HttpRequestResponse;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Transport;

import java.util.List;
import java.util.function.Consumer;

/** Gui request qua Burp, nen van di theo cai dat proxy, phien dang nhap va Logger cua Burp. */
final class BurpTransport implements Transport {

    private final Http http;
    private final Unpacker unpacker;
    private final Consumer<String> problems;

    BurpTransport(Http http, Unpacker unpacker, Consumer<String> problems) {
        this.http = http;
        this.unpacker = unpacker;
        this.problems = problems;
    }

    @Override
    public Exchange send(Req req, boolean forceHttp1, long waitMillis) {
        long start = System.nanoTime();
        try {
            HttpMode mode = forceHttp1 ? HttpMode.HTTP_1 : HttpMode.AUTO;
            if (waitMillis <= 0) return read(req, http.sendRequest(Messages.toBurp(req), mode), start);
            return read(req, http.sendRequest(Messages.toBurp(req), RequestOptions.requestOptions().withHttpMode(mode).withResponseTimeout(waitMillis)), start);
        } catch (RuntimeException e) {
            problems.accept(req + ": " + e.getMessage());
            return new Exchange(req, Resp.none());
        }
    }

    @Override
    public Exchange[] sendTogether(Req a, Req b) {
        long start = System.nanoTime();
        try {
            List<HttpRequestResponse> both = http.sendRequests(List.of(Messages.toBurp(a), Messages.toBurp(b)));
            return new Exchange[]{read(a, both.get(0), start), read(b, both.get(1), start)};
        } catch (RuntimeException e) {
            problems.accept(a + ": " + e.getMessage());
            return new Exchange[]{new Exchange(a, Resp.none()), new Exchange(b, Resp.none())};
        }
    }

    private Exchange read(Req req, HttpRequestResponse x, long start) {
        if (x == null || !x.hasResponse()) return new Exchange(req, Resp.none());
        double millis = x.timingData().map(t -> t.timeBetweenRequestSentAndStartOfResponse())
                .map(d -> d.toNanos() / 1e6).orElseGet(() -> (System.nanoTime() - start) / 1e6);
        return new Exchange(req, unpacker.read(x.response(), millis), new BurpRaw(x, unpacker, millis));
    }
}
