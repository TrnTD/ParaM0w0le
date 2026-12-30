package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanJob;

/** Diem dung chung: moi request deu di qua day de tam dung hoac thoat dung luc. */
public final class Gate {

    private boolean paused;
    private boolean closed;

    public synchronized void paused(boolean v) {
        paused = v;
        notifyAll();
    }

    public synchronized boolean paused() { return paused; }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }

    public synchronized boolean closed() { return closed; }

    /** Danh thuc cac luong dang cho sau khi doi trang thai mot API. */
    public synchronized void wake() { notifyAll(); }

    /** Cho neu dang tam dung, nem StoppedException neu scan bi dung. */
    public synchronized void check(ApiEntry api, ScanJob job) {
        while (!closed && !job.cancelled() && (paused || api.paused())) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new StoppedException();
            }
        }
        if (closed || job.cancelled()) throw new StoppedException();
    }
}
