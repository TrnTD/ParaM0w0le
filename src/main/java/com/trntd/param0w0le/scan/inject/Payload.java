package com.trntd.param0w0le.scan.inject;

import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.util.Text;

/** Viet gia tri sao cho ung dung nhan dung chuoi do, khong lam vo cu phap cua request. */
final class Payload {

    private static final String KEEP = "$._-~";

    private Payload() { }

    static String encode(InsertionPoint p, String value) {
        return switch (p.input()) {
            case "JSON field" -> value.replace("\\", "\\\\").replace("\"", "\\\"");
            case "header", "cookie", "HTTP/2 field" -> value;
            default -> percent(value);
        };
    }

    private static String percent(String value) {
        StringBuilder sb = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (Character.isLetterOrDigit(c) || KEEP.indexOf(c) >= 0) sb.append(c);
            else sb.append(Text.percent(String.valueOf(c)));
        }
        return sb.toString();
    }
}
