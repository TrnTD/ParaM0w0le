package com.trntd.param0w0le.util;

import com.trntd.param0w0le.net.Req;

import java.util.Optional;

/**
 * Viet request thanh lenh curl cho bash. Moi thu gui di phai dung nhu request goc,
 * nen request nao curl khong the gui y het thi tra ve rong thay vi mot lenh sai.
 */
public final class Curl {

    private static final int BIG_BODY = 1024 * 1024;

    private Curl() { }

    public static Optional<String> of(Req r) {
        boolean head = r.method().equals("HEAD");
        if (r.header("Transfer-Encoding") != null || !r.method().matches("[A-Za-z-]+") || !ascii(r.target()) || head && !r.body().isEmpty()) return Optional.empty();
        StringBuilder sb = new StringBuilder("curl -i -s -k --path-as-is --globoff ").append(r.http2() ? "--http2" : r.version().equals("HTTP/1.0") ? "--http1.0" : "--http1.1");
        if (head) sb.append(" --head");
        else if (!r.method().equals("GET") || !r.body().isEmpty()) sb.append(" -X ").append(r.method());
        for (String line : r.headerLines()) {
            if (!sendable(line)) return Optional.empty();
            int c = line.indexOf(':');
            // curl tu tinh do dai, chi ghi ra khi request co tinh khai sai
            if (line.substring(0, c).equalsIgnoreCase("Content-Length") && !r.body().isEmpty() && line.substring(c + 1).strip().equals(String.valueOf(r.body().length()))) continue;
            // curl hieu "Ten:" la bo header, "Ten;" moi la header rong
            sb.append(" \\\n  -H ").append(quote(line.substring(c + 1).isBlank() ? line.substring(0, c) + ";" : line));
        }
        for (String own : new String[]{"Host", "User-Agent", "Accept"}) if (r.header(own) == null) sb.append(" \\\n  -H '").append(own).append(":'");
        if (r.header("Accept-Encoding") != null) sb.append(" --compressed");
        String before = body(r, sb);
        boolean plainTarget = r.target().startsWith("/") && r.target().indexOf(' ') < 0 && r.target().indexOf('#') < 0;
        if (!plainTarget) {
            sb.append(" \\\n  --request-target ").append(quote(r.target()));
            // Git Bash tren Windows doi "/a" thanh duong dan o dia, bien nay tat viec do. Noi khac thi vo hai
            sb.insert(0, "MSYS_NO_PATHCONV=1 ");
        }
        return Optional.of(before + sb.append(" \\\n  ").append(quote(r.service().origin() + (plainTarget ? r.target() : "/"))));
    }

    /** Them body vao lenh. Tra ve phan phai dung truoc curl, khi body co byte khong an toan de truyen lam tham so. */
    private static String body(Req r, StringBuilder sb) {
        String b = r.body();
        if (b.isEmpty()) return "";
        if (r.header("Content-Type") == null) sb.append(" \\\n  -H 'Content-Type:'");
        if (b.length() >= BIG_BODY && r.header("Expect") == null) sb.append(" \\\n  -H 'Expect:'");
        if (ascii(b) && !b.startsWith("/")) {
            sb.append(" \\\n  --data-raw ").append(quote(b));
            return "";
        }
        sb.append(" \\\n  --data-binary @-");
        return "printf " + format(b) + " | ";
    }

    private static boolean ascii(String s) { return s.chars().allMatch(c -> c >= ' ' && c < 0x7f); }

    /** Dong viet sai chuan thi curl bo qua hoac hieu khac. */
    private static boolean sendable(String line) {
        int c = line.indexOf(':');
        return c > 0 && !line.startsWith("@") && ascii(line) && line.substring(0, c).matches("[!#$%&'*+.^_`|~0-9A-Za-z-]+");
    }

    private static String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    /** Doi so cho printf cua bash, viet duoc moi byte ke ca byte 0. Ba chu so nen chu di sau khong bi dinh vao. */
    private static String format(String s) {
        StringBuilder sb = new StringBuilder("'");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%') sb.append("%%");
            // dau '-' dung dau thi printf tuong la tuy chon, than multipart nao cung bat dau nhu vay
            else if (c >= ' ' && c < 0x7f && c != '\'' && c != '\\' && (i > 0 || c != '-')) sb.append(c);
            else sb.append(String.format("\\%03o", (int) c & 0xff));
        }
        return sb.append('\'').toString();
    }
}
