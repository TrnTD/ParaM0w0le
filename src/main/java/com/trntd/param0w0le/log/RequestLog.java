package com.trntd.param0w0le.log;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Tag;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Raw;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Giu cac request scan da gui, gioi han theo so luong va theo dung luong. Day thi bo cai cu nhat chua duoc danh dau.
 * Cai co mau hoac ghi chu duoc giu lai, nhung chi chiem toi da mot nua, qua nua thi cai cu nhat trong so do cung bi bo.
 */
public final class RequestLog implements Journal<LoggedRequest> {

    private static final long MB = 1024 * 1024;

    private final SettingsStore settings;
    private final Shelf<LoggedRequest> shelf = new Shelf<>();
    /** Moi dong tren shelf nam o dung mot trong hai ngan nay. */
    private final Shelf<LoggedRequest> plain = new Shelf<>();
    private final Shelf<LoggedRequest> marked = new Shelf<>();
    private long bytes;
    private long markedBytes;
    private int lastId;
    private int dropped;
    private int droppedMarked;

    public RequestLog(SettingsStore settings) { this.settings = settings; }

    public void add(ApiEntry api, ScanKind kind, Exchange e) {
        if (!settings.on("log requests")) return;
        Raw raw = e.keep();
        synchronized (this) {
            LoggedRequest r = LoggedRequest.of(++lastId, api, kind, e, raw);
            shelf.add(r);
            count(r);
            trim();
        }
    }

    private static boolean isMarked(Tag t) { return t.mark() != Mark.NONE || !t.note().isEmpty(); }

    private void count(LoggedRequest r) {
        bytes += r.size();
        if (isMarked(r.tag())) {
            marked.add(r);
            markedBytes += r.size();
        } else {
            plain.add(r);
        }
    }

    private void uncount(LoggedRequest r) {
        bytes -= r.size();
        if (marked.take(r)) markedBytes -= r.size();
        else plain.take(r);
    }

    private void trim() {
        int max = settings.number("log max requests");
        long maxBytes = settings.number("log max space") * MB;
        while (shelf.size() > max || bytes > maxBytes) {
            boolean tooManyMarked = marked.size() > max / 2 || markedBytes > maxBytes / 2;
            // luon giu lai cai moi nhat, du mot minh no da qua lon
            if (shelf.size() == 1 || !tooManyMarked && plain.size() <= 1) return;
            LoggedRequest old = tooManyMarked ? marked.oldest() : plain.oldest();
            uncount(old);
            shelf.take(old);
            dropped++;
            if (tooManyMarked) droppedMarked++;
        }
    }

    @Override
    public synchronized Changes<LoggedRequest> since(int id, int edit) { return shelf.since(id, edit); }

    /** Moi dong moi hon id nay, khong quan tam dong nao da bi bo. */
    public synchronized Changes<LoggedRequest> since(int id) { return new Changes<>(0, shelf.since(id, -1).added(), null); }

    public synchronized int size() { return shelf.size(); }

    /** Tong dung luong dang giu, tinh bang byte. */
    public synchronized long bytes() { return bytes; }

    /** So request cu da bo vi day, tinh tu lan xoa het gan nhat. */
    public synchronized int dropped() { return dropped; }

    /** Trong so do, bao nhieu cai co mau hoac ghi chu. */
    public synchronized int droppedMarked() { return droppedMarked; }

    public synchronized boolean hasNotes() { return marked.any(r -> !r.tag().note().isEmpty()); }

    public synchronized void mark(Collection<LoggedRequest> which, Mark m) {
        for (LoggedRequest r : which) retag(r, () -> r.tag().mark(m));
    }

    public synchronized void note(Collection<LoggedRequest> which, String note) {
        for (LoggedRequest r : which) retag(r, () -> r.tag().note(note));
    }

    /** Dong da bi bo van danh dau duoc, vi khung chi tiet co the con dang mo no. */
    private void retag(LoggedRequest r, Runnable change) {
        boolean here = shelf.has(r);
        if (here) uncount(r);
        change.run();
        if (here) count(r);
    }

    /** Tra ve nhung dong thuc su bi xoa, de hoan tac bang restore(). */
    public synchronized List<LoggedRequest> remove(Collection<LoggedRequest> which) {
        List<LoggedRequest> gone = new ArrayList<>();
        for (LoggedRequest r : which) {
            if (!shelf.take(r)) continue;
            uncount(r);
            gone.add(r);
        }
        return gone;
    }

    /** Dua cac dong vua xoa ve cho cu. Tra ve so dong con giu duoc, vi trong luc do Logger co the da day. */
    public synchronized int restore(Collection<LoggedRequest> which) {
        for (LoggedRequest r : which) if (shelf.putBack(r)) count(r);
        trim();
        return (int) which.stream().filter(shelf::has).count();
    }

    public synchronized List<LoggedRequest> clear() {
        List<LoggedRequest> gone = shelf.all();
        shelf.clear();
        plain.clear();
        marked.clear();
        bytes = 0;
        markedBytes = 0;
        dropped = 0;
        droppedMarked = 0;
        return gone;
    }
}
