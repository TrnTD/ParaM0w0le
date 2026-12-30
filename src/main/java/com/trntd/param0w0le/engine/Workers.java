package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.util.Text;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Cac luong scan: moi luong nhan mot API va chay lan luot cac scan cua no. Dung chung khoa voi ScanEngine. */
final class Workers {

    private final ScanEngine engine;
    private final JobRunner runner;
    private final GroupBook groups;
    private final Gate gate;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "ParaM0w0le scan");
        t.setDaemon(true);
        return t;
    });
    private boolean running;
    /** Nguoi dung bam Pause. Khi do viec moi chi xep hang, khong tu chay. */
    private boolean paused;
    private int active;

    Workers(ScanEngine engine, JobRunner runner, GroupBook groups, Gate gate) {
        this.engine = engine;
        this.runner = runner;
        this.groups = groups;
        this.gate = gate;
    }

    boolean running() { return running; }

    boolean paused() { return paused; }

    int active() { return active; }

    void start() {
        paused = false;
        running = true;
        gate.paused(false);
        dispatch();
    }

    void wake() {
        if (paused) return;
        running = true;
        dispatch();
    }

    void pause() {
        paused = true;
        gate.paused(true);
        running = false;
    }

    void close() {
        gate.close();
        pool.shutdownNow();
        try {
            pool.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    void dispatch() {
        synchronized (engine) {
            fill();
        }
    }

    private void fill() {
        groups.settle();
        if (!running || gate.closed()) return;
        while (active < engine.settings().number("thread pool size")) {
            ApiEntry next = next();
            if (next == null) break;
            next.busy(true);
            active++;
            pool.execute(() -> work(next));
        }
        if (active == 0) finished();
    }

    private ApiEntry next() {
        return engine.apis().stream().filter(a -> !a.busy() && !a.paused() && may(a)).findFirst().orElse(null);
    }

    /** Co viec lam ngay duoc. Viec kiem tra lai thi khong phai cho toi luot trong nhom. */
    private boolean may(ApiEntry a) {
        ScanJob j = a.nextWaiting();
        return j != null && (j.isCheck() || groups.turn(a));
    }

    private ScanJob take(ApiEntry api) {
        synchronized (engine) {
            return ready(api);
        }
    }

    private ScanJob ready(ApiEntry api) {
        if (!running || api.paused() || !engine.apis().contains(api) || active > engine.settings().number("thread pool size")) return null;
        if (!may(api)) return null;
        ScanJob j = api.nextWaiting();
        j.state(JobState.RUNNING);
        if (!j.isCheck()) groups.took(api);
        return j;
    }

    private void work(ApiEntry api) {
        try {
            for (ScanJob j = take(api); j != null; j = take(api)) {
                runner.run(api, j);
                if (j.isCheck()) api.checked(j); else after(api, j);
            }
        } finally {
            synchronized (engine) {
                active--;
                api.busy(false);
                dispatch();
            }
        }
    }

    /** Nhom dat la dung khi loi thi mot scan hong lam ca nhom dung. */
    private void after(ApiEntry api, ScanJob j) {
        synchronized (engine) {
            stopGroup(api, j);
        }
    }

    private void stopGroup(ApiEntry api, ScanJob j) {
        ApiGroup g = groups.of(api);
        if (j.state() != JobState.FAILED || j.cancelled() || g == null || !g.going() || g.fail() != ApiGroup.Fail.STOP) return;
        engine.log().warn(g.name() + " stopped, because " + j.kind().label + " failed on " + api.label());
        engine.groups().stop(g);
    }

    private void finished() {
        if (engine.apis().stream().anyMatch(a -> a.nextWaiting() != null)) {
            // chi con API dang bi giu lai hoac tam dung, bam Resume o API do thi chay tiep
            running = false;
            return;
        }
        if (engine.apis().isEmpty()) {
            running = false;
            return;
        }
        if (engine.settings().on("infinite scan") && engine.apis().stream().flatMap(a -> a.jobs().stream()).anyMatch(j -> j.state() == JobState.DONE)) {
            engine.log().info("Every scan has finished, starting over");
            engine.restart(engine.apis());
            return;
        }
        running = false;
        engine.log().info("Every scan has finished: " + Text.plural(engine.findings().all().size(), "find"));
    }
}
