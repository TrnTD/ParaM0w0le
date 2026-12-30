package com.trntd.param0w0le.net;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mot HTTP response bat bien. status = 0 nghia la khong nhan duoc tra loi. */
public final class Resp {

    private static final Resp NONE = new Resp(0, "", "", 0);

    private final int status;
    private final String head;
    private final String body;
    private final double millis;

    private Resp(int status, String head, String body, double millis) {
        this.status = status;
        this.head = head;
        this.body = body;
        this.millis = millis;
    }

    public static Resp none() { return NONE; }

    public static Resp parse(byte[] raw, double millis) {
        return parse(new String(raw, StandardCharsets.ISO_8859_1), millis);
    }

    public static Resp parse(String text, double millis) {
        int split = text.indexOf("\r\n\r\n");
        String head = split < 0 ? text : text.substring(0, split);
        int status = 0;
        String[] first = head.split("\r\n", 2)[0].split(" ", 3);
        if (first.length > 1) {
            try {
                status = Integer.parseInt(first[1].trim());
            } catch (NumberFormatException ignored) {
                // dong dau hong: coi nhu khong co tra loi
            }
        }
        return new Resp(status, head, split < 0 ? "" : text.substring(split + 4), millis);
    }

    public Resp withBody(String b) { return new Resp(status, head, b, millis); }

    public boolean ok() { return status != 0; }
    public int status() { return status; }
    public String head() { return head; }
    public String body() { return body; }
    /** Thoi gian tu luc gui xong toi luc co byte dau tien, tinh bang ms. */
    public double millis() { return millis; }

    public String header(String name) {
        for (String line : headerLines()) {
            if (Req.nameOf(line).equalsIgnoreCase(name)) return Req.valueOf(line);
        }
        return null;
    }

    public List<String> headerLines() {
        String[] l = head.split("\r\n");
        List<String> out = new ArrayList<>(l.length);
        for (int i = 1; i < l.length; i++) out.add(l[i]);
        return out;
    }

    public List<String> headerNames() {
        return headerLines().stream().map(Req::nameOf).toList();
    }

    public String contentType() {
        String t = header("Content-Type");
        return t == null ? "" : t.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    public boolean contains(String s) { return body.contains(s) || head.contains(s); }

    public String text() { return ok() ? head + "\r\n\r\n" + body : ""; }

    public byte[] bytes() { return text().getBytes(StandardCharsets.ISO_8859_1); }
}
