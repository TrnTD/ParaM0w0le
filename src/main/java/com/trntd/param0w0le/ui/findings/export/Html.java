package com.trntd.param0w0le.ui.findings.export;

/** Viet chu tu may chu vao HTML ma khong chu nao thanh the hay thuoc tinh. */
final class Html {

    private Html() { }

    static String text(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 32);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> {
                    if (hidden(c)) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.toString();
    }

    /** Ky tu dieu khien, va ky tu dao chieu chu co the lam nguoi doc hieu sai. */
    private static boolean hidden(char c) {
        return c < 0x20 && c != '\n' && c != '\t' || c >= 0x7f && c < 0xa0 || c >= 0x202a && c <= 0x202e || c >= 0x2066 && c <= 0x2069;
    }

    /** Lam sach va to sang marker. */
    static String marked(String s, String marker) {
        if (marker.isEmpty()) return text(s);
        // tim truoc roi moi lam sach, de marker nhu "amp" khong cat vao giua "&amp;"
        StringBuilder sb = new StringBuilder(s.length() + 64);
        int from = 0;
        for (int i = s.indexOf(marker); i >= 0; i = s.indexOf(marker, from)) {
            sb.append(text(s.substring(from, i))).append("<mark>").append(text(marker)).append("</mark>");
            from = i + marker.length();
        }
        return sb.append(text(s.substring(from))).toString();
    }
}
