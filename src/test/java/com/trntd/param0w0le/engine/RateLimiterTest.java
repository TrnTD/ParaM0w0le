package com.trntd.param0w0le.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterTest {

    @Test
    void holdsTheLimitAcrossThreads() throws Exception {
        RateLimiter r = new RateLimiter(() -> 100, () -> true);
        long start = System.nanoTime();
        Thread[] all = new Thread[5];
        for (int i = 0; i < all.length; i++) {
            all[i] = Thread.ofVirtual().start(() -> {
                try {
                    for (int j = 0; j < 10; j++) r.acquire();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        for (Thread t : all) t.join();
        double ms = (System.nanoTime() - start) / 1e6;
        assertTrue(ms >= 480, "50 requests at 100 per second took " + ms + " ms");
    }

    @Test
    void halvesOnceForABurstOfErrors() {
        RateLimiter r = new RateLimiter(() -> 40, () -> true);
        assertEquals(20, r.slowDown());
        assertEquals(0, r.slowDown());
        assertTrue(r.slowed());
        assertEquals(0, new RateLimiter(() -> 40, () -> false).slowDown());
    }
}
