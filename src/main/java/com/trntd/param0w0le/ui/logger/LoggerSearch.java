package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;

import javax.swing.SwingWorker;
import java.util.List;
import java.util.function.BiConsumer;

/** Tim trong noi dung tin nhan o luong phu, xong thi tra ket qua ve luong giao dien. */
final class LoggerSearch extends SwingWorker<List<LoggedRequest>, Void> {

    private final LoggerFilter filter;
    private final List<LoggedRequest> from;
    private final BiConsumer<LoggerSearch, List<LoggedRequest>> onDone;

    LoggerSearch(LoggerFilter filter, List<LoggedRequest> from, BiConsumer<LoggerSearch, List<LoggedRequest>> onDone) {
        this.filter = filter;
        this.from = from;
        this.onDone = onDone;
    }

    @Override
    protected List<LoggedRequest> doInBackground() { return from.stream().takeWhile(r -> !isCancelled()).filter(this::matches).toList(); }

    private boolean matches(LoggedRequest r) {
        try {
            return filter.test(r);
        } catch (RuntimeException e) {
            // Burp da don file tam cua tin nhan nay
            return false;
        }
    }

    @Override
    protected void done() {
        if (isCancelled()) return;
        try {
            onDone.accept(this, get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException e) {
            onDone.accept(this, List.of());
        }
    }
}
