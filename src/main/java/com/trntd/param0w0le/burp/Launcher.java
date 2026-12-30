package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import com.trntd.param0w0le.engine.AddResult;
import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Dua request tu cac cho khac nhau cua Burp vao danh sach va bat dau scan. */
final class Launcher {

    private final ScanEngine engine;
    private final Unpacker unpacker;
    /** Nhom vua them vao gan nhat dung dau. */
    private final List<ApiGroup> recent = new CopyOnWriteArrayList<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ParaM0w0le menu");
        t.setDaemon(true);
        return t;
    });

    Launcher(ScanEngine engine, Unpacker unpacker) {
        this.engine = engine;
        this.unpacker = unpacker;
    }

    /** Lam lan luot theo thu tu nguoi dung bam, khong giu luong giao dien. */
    void later(List<HttpRequestResponse> selected, Collection<ScanKind> kinds) { worker.execute(() -> scan(selected, kinds)); }

    /** API trong danh sach giong request nay, null neu chua co. */
    ApiEntry known(HttpRequestResponse x) { return engine.similar(Messages.exchange(x, unpacker)); }

    /** Cac nhom cua host nay, nhom vua them vao gan nhat dung truoc. */
    List<ApiGroup> recent(String host) {
        List<ApiGroup> all = new ArrayList<>(recent);
        all.retainAll(engine.groups().on(host));
        for (ApiGroup g : engine.groups().on(host)) if (!all.contains(g)) all.add(g);
        return all;
    }

    /** Nhom cua host nay vua duoc them vao gan nhat, null neu chua them lan nao. */
    ApiGroup last(String host) { return recent.stream().filter(engine.groups().on(host)::contains).findFirst().orElse(null); }

    private void used(List<ApiGroup> in) {
        recent.removeAll(in);
        recent.addAll(0, in);
    }

    Groups groups() { return engine.groups(); }

    /** Chi them vao nhom, khong tu chon scan nao. Nguoi dung chon scan cho ca nhom o tab APIs. API da co san thi giu scan cua no. */
    void group(List<HttpRequestResponse> selected, Into into) {
        worker.execute(() -> {
            List<Exchange> all = selected.stream().filter(x -> x.request() != null && x.request().httpService() != null).map(x -> Messages.exchange(x, unpacker)).toList();
            AddResult r = engine.groups().add(all, List.of(), false, into);
            List<ApiGroup> in = all.stream().map(engine::similar).filter(Objects::nonNull).map(engine.groups()::of).filter(Objects::nonNull).distinct().toList();
            if (in.isEmpty()) {
                engine.log().info("Added nothing to the group" + (r.filtered() > 0 ? ", your filters skip " + Text.plural(r.filtered(), "request") : ""));
                return;
            }
            used(in);
            boolean going = in.stream().anyMatch(ApiGroup::going);
            engine.log().info("Added " + Text.plural(r.added().size(), "new API") + " to " + String.join(", ", in.stream().map(ApiGroup::name).toList())
                    + (r.same() > 0 ? ", " + r.same() + " already in the list" : "") + (!r.added().isEmpty() ? ". Choose the scans in the APIs tab" : going ? "" : ". Press Start on the group to scan"));
        });
    }

    void close() { worker.shutdownNow(); }

    void scan(List<HttpRequestResponse> selected, Collection<ScanKind> kinds) {
        List<Exchange> fresh = new ArrayList<>();
        int again = 0;
        for (HttpRequestResponse x : selected) {
            if (x.request() == null || x.request().httpService() == null) continue;
            Exchange e = Messages.exchange(x, unpacker);
            ApiEntry known = engine.similar(e);
            if (known == null) {
                fresh.add(e);
                continue;
            }
            // API da co trong danh sach: chay dung cac scan vua chon, scan dang chay do thi de yen
            for (ScanKind k : kinds) if (known.job(k) == null || !known.job(k).state().busy()) engine.restart(known, k);
            again++;
        }
        AddResult r = engine.add(fresh, kinds);
        // dang Pause all thi chi xep hang, khong lam moi thu chay lai
        engine.wake();
        StringBuilder say = new StringBuilder("Added " + Text.plural(r.added().size(), "API"));
        if (again > 0) say.append(", scanning ").append(Text.plural(again, "API")).append(" already in the list");
        if (r.same() > 0) say.append(", skipped ").append(r.same()).append(" that look the same");
        if (r.filtered() > 0) say.append(", skipped ").append(r.filtered()).append(" because of your filters");
        if (engine.paused() && !kinds.isEmpty()) say.append(". Everything is paused, press Resume all to scan");
        engine.log().info(say.toString());
    }

    void scan(HttpRequest req, HttpResponse resp, Collection<ScanKind> kinds) {
        Exchange e = Messages.exchange(HttpRequestResponse.httpRequestResponse(req, resp), unpacker);
        if (engine.add(List.of(e), kinds).added().isEmpty()) return;
        engine.wake();
    }
}
