package com.trntd.param0w0le.engine;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Gioi han so request moi giay cho moi luong cong lai, va tu giam toc khi may chu qua tai. */
public final class RateLimiter {

    private static final long SECOND = 1_000_000_000L;
    private static final long CALM = 30 * SECOND;
    private static final long REACT = 2 * SECOND;

    private final IntSupplier limit;
    private final BooleanSupplier backOff;
    private final long[] recent = new long[4096];
    private int head;
    private long nextSlot;
    private double slowTo;
    private long lastSlow;

    public RateLimiter(IntSupplier limit, BooleanSupplier backOff) {
        this.limit = limit;
        this.backOff = backOff;
    }

    /** Cho toi luot. Tra ve ngay khi khong gioi han. */
    public void acquire() throws InterruptedException {
        long wait;
        synchronized (this) {
            long now = System.nanoTime();
            double rate = rate(now);
            long slot = rate <= 0 ? now : Math.max(now, nextSlot);
            if (rate > 0) nextSlot = slot + (long) (SECOND / rate);
            recent[head] = slot;
            head = (head + 1) % recent.length;
            wait = slot - now;
        }
        if (wait > 0) Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
    }

    /** Toc do dang ap dung, 0 = khong gioi han. */
    private double rate(long now) {
        int max = limit.getAsInt();
        if (slowTo > 0 && now - lastSlow > CALM) {
            slowTo *= 2;
            lastSlow = now;
            if (max > 0 && slowTo >= max || slowTo > 1000) slowTo = 0;
        }
        return slowTo > 0 && backOff.getAsBoolean() ? (max > 0 ? Math.min(max, slowTo) : slowTo) : max;
    }

    /** Goi khi gap 429 hoac 503. Tra ve toc do moi neu vua giam, 0 neu khong doi. */
    public synchronized int slowDown() {
        long now = System.nanoTime();
        if (!backOff.getAsBoolean() || slowTo > 0 && now - lastSlow < REACT) return 0;
        double current = rate(now);
        if (current <= 0) current = Math.max(2, perSecond());
        slowTo = Math.max(1, current / 2);
        lastSlow = now;
        return (int) Math.round(slowTo);
    }

    /** So request da gui trong giay vua qua. */
    public synchronized int perSecond() {
        long now = System.nanoTime();
        int n = 0;
        for (long t : recent) if (t != 0 && t <= now && now - t < SECOND) n++;
        return n;
    }

    public synchronized boolean slowed() { return slowTo > 0; }
}
