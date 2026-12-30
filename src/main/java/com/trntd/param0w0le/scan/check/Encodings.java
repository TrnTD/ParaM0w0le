package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.util.Text;

import java.nio.charset.StandardCharsets;

/** Cac cach ma hoa la ma may chu co the tu doi lai thanh chu thuong. */
final class Encodings {

    private Encodings() { }

    /** UTF-8 dai hon can thiet: moi ky tu dung length byte. */
    static String overlong(String s, int length) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            int lead = 0x100 - (1 << 8 - length);
            sb.append((char) (lead | c >> 6 * (length - 1)));
            for (int i = length - 2; i >= 0; i--) sb.append((char) (0x80 | c >> 6 * i & 0x3f));
        }
        return sb.toString();
    }

    /** Ma vuot qua gioi han Unicode, byte cuoi trung voi ky tu that khi bi cat. */
    static String overflow(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) sb.append("\u00f4\u0090\u0080").append((char) (0x80 + c & 0xff));
        return sb.toString();
    }

    /** Chu va so nam trong vong tron, chuan hoa Unicode se doi ve chu thuong. */
    static String circled(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= 'a' && c <= 'z') sb.append((char) (0x24d0 + c - 'a'));
            else if (c >= 'A' && c <= 'Z') sb.append((char) (0x24b6 + c - 'A'));
            else if (c >= '1' && c <= '9') sb.append((char) (0x2460 + c - '1'));
            else sb.append(c == '0' ? '\u24ea' : c);
        }
        return new String(sb.toString().getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }

    static String quotedOctal(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) sb.append(String.format("\\%03o", (int) c));
        return sb.append('"').toString();
    }

    static String quotedChars(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) sb.append('\\').append(c);
        return sb.append('"').toString();
    }

    static String percent(String s) { return Text.percent(s); }
}
