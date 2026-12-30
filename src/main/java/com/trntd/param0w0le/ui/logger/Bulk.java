package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;

import javax.swing.SwingWorker;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;

/** Lam mot viec tren nhieu request o luong phu, bao tien do va dung giua chung duoc. */
final class Bulk extends SwingWorker<Integer, Integer> {

    interface Job extends AutoCloseable {

        void each(LoggedRequest r) throws IOException;

        /** Xong tron ven. Khong duoc goi khi bi dung hoac hong giua chung. */
        default void finish() throws IOException { }

        /** Luon duoc goi, ke ca khi bi dung hoac hong. */
        @Override
        default void close() throws IOException { }
    }

    interface Done {

        /** missed: so request Burp khong con giu noi dung. error = null khi moi viec on. */
        void tell(boolean cancelled, int missed, String error);
    }

    private final List<LoggedRequest> rows;
    private final Job job;
    private final IntConsumer progress;
    private final Done done;
    private volatile boolean stop;
    private volatile boolean finished;

    Bulk(List<LoggedRequest> rows, Job job, IntConsumer progress, Done done) {
        this.rows = rows;
        this.job = job;
        this.progress = progress;
        this.done = done;
    }

    /** Khong dung cancel(), vi khi do done() chay truoc luc file duoc dong. */
    void stop() { stop = true; }

    /** Lam ngay tren luong dang goi, cho vai dong. */
    static int now(List<LoggedRequest> rows, Job job) throws IOException {
        try (job) {
            int missed = 0;
            for (LoggedRequest r : rows) if (!tried(job, r)) missed++;
            job.finish();
            return missed;
        }
    }

    private static boolean tried(Job job, LoggedRequest r) throws IOException {
        try {
            job.each(r);
            return true;
        } catch (RuntimeException e) {
            // Burp da don file tam cua tin nhan nay
            return false;
        }
    }

    @Override
    protected Integer doInBackground() throws IOException {
        try (job) {
            int missed = 0;
            for (int i = 0; i < rows.size() && !stop; i++) {
                if (!tried(job, rows.get(i))) missed++;
                publish(i + 1);
            }
            if (stop) return missed;
            job.finish();
            finished = true;
            return missed;
        }
    }

    @Override
    protected void process(List<Integer> steps) { if (!isDone()) progress.accept(steps.get(steps.size() - 1)); }

    @Override
    protected void done() {
        try {
            int missed = get();
            done.tell(!finished, missed, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            done.tell(false, 0, String.valueOf(e.getCause().getMessage()));
        }
    }
}
