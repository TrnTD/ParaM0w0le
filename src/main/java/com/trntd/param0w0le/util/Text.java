package com.trntd.param0w0le.util;

/** Vai ham xu ly chuoi dung chung. */
public final class Text {

    private Text() { }

    public static int count(String text, String part) {
        if (part.isEmpty()) return 0;
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) n++;
        return n;
    }

    public static int count(String text, char c) {
        int n = 0;
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) == c) n++;
        return n;
    }

    public static String replaceOnce(String text, String from, String to) {
        int i = text.indexOf(from);
        return i < 0 ? text : text.substring(0, i) + to + text.substring(i + from.length());
    }

    public static String capital(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    public static String cut(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }

    public static String plural(long n, String word) {
        if (n == 1) return "1 " + word;
        String many = word.endsWith("y") ? word.substring(0, word.length() - 1) + "ies" : word + "s";
        return String.format("%,d %s", n, many);
    }

    /** Ma hoa vua du cho param, giong Param Miner: giu nguyen cac ky tu la de may chu tu xu ly. */
    public static String encodeParam(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean special = c <= ' ' || c > 0x7e || "%&#;+".indexOf(c) >= 0;
            if (special) sb.append(String.format("%%%02x", c & 0xff));
            else sb.append(c);
        }
        return sb.toString();
    }

    /** Ma hoa moi byte thanh %XX. */
    public static String percent(String s) {
        StringBuilder sb = new StringBuilder(s.length() * 3);
        for (int i = 0; i < s.length(); i++) sb.append(String.format("%%%02X", s.charAt(i) & 0xff));
        return sb.toString();
    }

    public static String decodeUrl(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%' && i + 2 < s.length()) {
                int hi = Character.digit(s.charAt(i + 1), 16);
                int lo = Character.digit(s.charAt(i + 2), 16);
                if (hi >= 0 && lo >= 0) {
                    sb.append((char) (hi * 16 + lo));
                    i += 2;
                    continue;
                }
            }
            sb.append(c == '+' ? ' ' : c);
        }
        return sb.toString();
    }
}
