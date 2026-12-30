package com.trntd.param0w0le.net;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Mot HTTP request bat bien. Moi header giu nguyen dong goc, nho do gui duoc ca header viet sai chuan.
 * Chuoi dung ISO-8859-1 nen moi ky tu ung voi dung mot byte.
 */
public final class Req {

    private final Service service;
    private final String method;
    private final String target;
    private final String version;
    private final List<String> lines;
    private final String body;

    private Req(Service service, String method, String target, String version, List<String> lines, String body) {
        this.service = service;
        this.method = method;
        this.target = target;
        this.version = version;
        this.lines = List.copyOf(lines);
        this.body = body;
    }

    public static Req parse(Service service, byte[] raw) {
        return parse(service, new String(raw, StandardCharsets.ISO_8859_1));
    }

    public static Req parse(Service service, String text) {
        int split = text.indexOf("\r\n\r\n");
        String head = split < 0 ? text : text.substring(0, split);
        String body = split < 0 ? "" : text.substring(split + 4);
        String[] parts = head.split("\r\n");
        String first = parts[0];
        int a = first.indexOf(' ');
        int b = first.lastIndexOf(' ');
        String method = a < 0 ? first : first.substring(0, a);
        boolean hasVersion = b > a && first.startsWith("HTTP/", b + 1);
        String target = a < 0 ? "/" : first.substring(a + 1, hasVersion ? b : first.length());
        List<String> lines = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) lines.add(parts[i]);
        }
        return new Req(service, method, target, hasVersion ? first.substring(b + 1) : "HTTP/1.1", lines, body);
    }

    public Service service() { return service; }
    public String method() { return method; }
    public String target() { return target; }
    public String version() { return version; }
    public List<String> headerLines() { return lines; }
    public String body() { return body; }
    public boolean http2() { return version.startsWith("HTTP/2"); }

    public String path() {
        int q = target.indexOf('?');
        return q < 0 ? target : target.substring(0, q);
    }

    public String query() {
        int q = target.indexOf('?');
        return q < 0 ? "" : target.substring(q + 1);
    }

    public String url() {
        return target.startsWith("/") ? service.origin() + target : target;
    }

    static String nameOf(String line) {
        int c = line.indexOf(':', line.startsWith(":") ? 1 : 0);
        return c < 0 ? line : line.substring(0, c);
    }

    static String valueOf(String line) {
        int c = line.indexOf(':', line.startsWith(":") ? 1 : 0);
        return c < 0 ? "" : line.substring(c + 1).strip();
    }

    /** Gia tri header, hoac null neu khong co. */
    public String header(String name) {
        for (String line : lines) {
            if (nameOf(line).equalsIgnoreCase(name)) return valueOf(line);
        }
        return null;
    }

    public List<String> headerNames() {
        return lines.stream().map(Req::nameOf).toList();
    }

    public Req withMethod(String m) { return new Req(service, m, target, version, lines, body); }
    public Req withTarget(String t) { return new Req(service, method, t, version, lines, body); }
    public Req withService(Service s) { return new Req(s, method, target, version, lines, body); }
    public Req withLines(List<String> l) { return new Req(service, method, target, version, l, body); }

    public Req asHttp1() {
        return http2() ? new Req(service, method, target, "HTTP/1.1", lines, body) : this;
    }

    /** Thay header dang co, hoac them vao cuoi. */
    public Req withHeader(String name, String value) {
        List<String> out = new ArrayList<>(lines);
        for (int i = 0; i < out.size(); i++) {
            if (nameOf(out.get(i)).equalsIgnoreCase(name)) {
                out.set(i, nameOf(out.get(i)) + ": " + value);
                return withLines(out);
            }
        }
        out.add(name + ": " + value);
        return withLines(out);
    }

    /** Them nguyen van mot dong header, ke ca khi viet sai chuan. */
    public Req withRawLine(String line) {
        List<String> out = new ArrayList<>(lines);
        out.add(line);
        return withLines(out);
    }

    public Req withoutHeader(String name) {
        return withoutLines(line -> nameOf(line).equalsIgnoreCase(name));
    }

    public Req withoutLines(Predicate<String> drop) {
        return withLines(lines.stream().filter(drop.negate()).toList());
    }

    /** Doi body va sua lai Content-Length. */
    public Req withBody(String b) {
        Req r = new Req(service, method, target, version, lines, b);
        return b.isEmpty() && header("Content-Length") == null ? r : r.withHeader("Content-Length", String.valueOf(b.length()));
    }

    /** Doi body nhung giu nguyen Content-Length, dung cho request long trong duong ham. */
    public Req withBodyKeepingLength(String b) {
        return new Req(service, method, target, version, lines, b);
    }

    public Req appendQuery(String pair) {
        String sep = !target.contains("?") ? "?" : target.endsWith("?") || target.endsWith("&") ? "" : "&";
        return withTarget(target + sep + pair);
    }

    public Req appendPath(String suffix) {
        if (suffix.isEmpty()) return this;
        int q = target.indexOf('?');
        return withTarget(q < 0 ? target + suffix : target.substring(0, q) + suffix + target.substring(q));
    }

    public boolean contains(String s) { return text().contains(s); }

    public String text() {
        StringBuilder sb = new StringBuilder(256 + body.length());
        sb.append(method).append(' ').append(target).append(' ').append(version).append("\r\n");
        for (String l : lines) sb.append(l).append("\r\n");
        return sb.append("\r\n").append(body).toString();
    }

    public byte[] bytes() { return text().getBytes(StandardCharsets.ISO_8859_1); }

    @Override
    public String toString() { return method + " " + target; }
}
