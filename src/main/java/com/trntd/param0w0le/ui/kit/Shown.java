package com.trntd.param0w0le.ui.kit;

import java.nio.charset.StandardCharsets;

/** Doi chuoi 1 byte 1 ky tu cua engine thanh chu UTF-8 de hien. */
public final class Shown {

    /** Trang qua dai lam khung chu cham, phan sau khong can cho viec doc nhanh. */
    private static final int MAX = 200_000;

    private Shown() { }

    public static String text(String raw) {
        String s = raw.length() > MAX ? raw.substring(0, MAX) + "\r\n[cut here, send it to Repeater to see everything]" : raw;
        return new String(s.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8).replace("\r\n", "\n").replace('\r', '\n');
    }
}
