package com.trntd.param0w0le.support;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Transport;
import com.trntd.param0w0le.util.Text;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Trang web gia chay trong bo nho, co the co cache, de test scan ma khong can mang. */
public final class FakeSite implements Transport {

    private final Function<Req, String> app;
    private Function<Req, String> cacheKey;
    private Function<Req, Double> delay = r -> 0.0;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final Random random = new Random(7);
    public final List<Req> seen = new CopyOnWriteArrayList<>();

    /** app nhan request, tra ve response dang text. */
    public FakeSite(Function<Req, String> app) { this.app = app; }

    public FakeSite cachedBy(Function<Req, String> key) {
        cacheKey = key;
        return this;
    }

    public FakeSite slowedBy(Function<Req, Double> d) {
        delay = d;
        return this;
    }

    @Override
    public synchronized Exchange send(Req req, boolean forceHttp1, long waitMillis) {
        seen.add(req);
        String key = cacheKey == null ? null : cacheKey.apply(req);
        String answer = key == null ? app.apply(req) : cache.computeIfAbsent(key, k -> app.apply(req));
        double millis = 20 + random.nextDouble() * 10 + delay.apply(req);
        // chi tinh, khong cho that, de test chay nhanh
        if (waitMillis > 0 && millis > waitMillis) answer = null;
        return new Exchange(req, answer == null ? Resp.none() : Resp.parse(answer, millis));
    }

    @Override
    public Exchange[] sendTogether(Req a, Req b) { return new Exchange[]{send(a, false), send(b, false)}; }

    public static String page(int status, String type, String body, String... headers) {
        StringBuilder sb = new StringBuilder("HTTP/1.1 " + status + " X\r\nServer: fake\r\nContent-Type: " + type + "\r\n");
        for (String h : headers) sb.append(h).append("\r\n");
        return sb.append("\r\n").append(body).toString();
    }

    public static String json(String body) { return page(200, "application/json", body); }

    /** Gia tri param trong query string hoac chuoi a=1&b=2, null neu khong co. */
    public static String param(String text, String name) {
        for (String p : text.split("&")) {
            String[] kv = p.split("=", 2);
            if (kv[0].equals(name)) return kv.length > 1 ? Text.decodeUrl(kv[1]) : "";
        }
        return null;
    }
}
