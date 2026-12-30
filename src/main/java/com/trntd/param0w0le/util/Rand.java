package com.trntd.param0w0le.util;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** Sinh chuoi ngau nhien. Ky tu dau luon la chu cai sau 'f' de khong bi hieu nham la so hex. */
public final class Rand {

    private static final String START = "ghijklmnopqrstuvwxyz";
    private static final String ALL = "0123456789abcdefghijklmnopqrstuvwxyz";

    private Rand() { }

    public static String text(int length) { return text(ThreadLocalRandom.current(), length); }

    public static String token() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return text(r, 4 + r.nextInt(7)) + r.nextInt(9);
    }

    /** Cung mot chuoi vao thi luon ra cung mot ma 8 ky tu. */
    public static String hash(String seed) { return text(new Random(seed.hashCode()), 8); }

    private static String text(Random r, int length) {
        StringBuilder sb = new StringBuilder(length);
        sb.append(START.charAt(r.nextInt(START.length())));
        for (int i = 1; i < length; i++) sb.append(ALL.charAt(r.nextInt(ALL.length())));
        return sb.toString();
    }
}
