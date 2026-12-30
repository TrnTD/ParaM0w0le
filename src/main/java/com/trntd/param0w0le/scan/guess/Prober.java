package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.engine.StoppedException;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.guess.send.NameSender;
import com.trntd.param0w0le.scan.guess.send.TunnelNames;
import com.trntd.param0w0le.scan.mutate.HeaderMutation;

import java.util.List;

/** Gui mot nhom ten va tra ve chan dung cua response. */
public final class Prober {

    /** Duong ham hong qua nhieu lan, khong the do tiep. */
    static final class TunnelClosed extends RuntimeException {
        TunnelClosed() { super("The inner response was missing too many times", null, false, false); }
    }

    private static final long QUICK_LEAST_MS = 3_000;
    private static final int QUICK_TIMES = 5;

    private final ScanContext c;
    private final InputType type;
    private final Marker marker;
    private final NameSender names;
    private final boolean tunnel;
    /** Tra loi cham nhat trong luc do binh thuong, tinh bang ms. */
    private double slowest;

    Prober(ScanContext c, InputType type) {
        this.c = c;
        this.type = type;
        this.marker = new Marker(c.options(), c.base().service().host());
        this.names = NameSender.create(type, c.base(), marker, c.options());
        this.tunnel = names instanceof TunnelNames;
    }

    public InputType type() { return type; }
    public Marker marker() { return marker; }
    public NameSender names() { return names; }

    public Profile probe(String name) { return probe(List.of(name), null); }

    public Profile probe(List<String> batch, HeaderMutation mutation) {
        return Profile.of(exchange(batch, mutation), c.options());
    }

    /** Gui dung mot lan va cho co han, cho luc do hang loat ten. */
    Profile once(List<String> batch, HeaderMutation mutation, long wait) {
        if (tunnel) return probe(batch, mutation);
        return Profile.of(c.sender().once(c.buster().apply(request(batch, mutation)), mutation != null, wait), c.options());
    }

    /** Ghi nho API nay binh thuong tra loi cham nhat la bao lau. */
    void learnSpeed(Profile p) { slowest = Math.max(slowest, p.latest().resp().millis()); }

    /** Cho gap nhieu lan luc binh thuong la du biet khong co tra loi, khoi phai cho het gio. */
    long quickWait() {
        long most = c.sender().longestWait();
        long quick = Math.max(QUICK_LEAST_MS, (long) (slowest * QUICK_TIMES));
        return most > 0 ? Math.min(most, quick) : quick;
    }

    public Profile value(String name, String value) { return probe(Marker.nameOf(name) + "~" + value); }

    public Exchange exchange(List<String> batch, HeaderMutation mutation) {
        Req r = request(batch, mutation);
        return tunnel ? throughTunnel(r) : c.sender().send(c.buster().apply(r), mutation != null);
    }

    private Req request(List<String> batch, HeaderMutation mutation) {
        Req r = names.build(batch);
        return mutation == null ? r : mutate(r, batch, mutation);
    }

    private static Req mutate(Req r, List<String> batch, HeaderMutation m) {
        int from = r.headerLines().size() - batch.size();
        List<String> lines = new java.util.ArrayList<>(r.headerLines());
        for (int i = from; i < lines.size(); i++) lines.set(i, m.apply(lines.get(i)));
        return r.withLines(lines);
    }

    /** Lay response long ben trong. Thieu thi thu lai theo cai dat. */
    private Exchange throughTunnel(Req r) {
        int left = c.options().number("tunnelling retry count");
        while (true) {
            Exchange e = c.sender().send(c.buster().apply(r));
            int inner = e.resp().body().indexOf("HTTP/1.");
            if (inner >= 0) return new Exchange(e.req(), Resp.parse(e.resp().body().substring(inner), e.resp().millis()));
            if (--left <= 0) {
                if (c.options().on("abort on tunnel failure")) throw new TunnelClosed();
                return e;
            }
            if (c.job().cancelled()) throw new StoppedException();
        }
    }
}
