package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.ui.findings.compare.Comparison;
import com.trntd.param0w0le.ui.findings.compare.LineDiff;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Doan chu can to sang trong mot bang chung: input da gui, va cho response doi theo no. Rong neu khong chi ra duoc. */
public record Highlight(String request, String response) {

    static final Highlight NONE = new Highlight("", "");

    /** Nhung header luc nao cung doi, khong noi len dieu gi. */
    private static final Pattern NOISE = Pattern.compile("(?i)(date|age|expires|last-modified|etag|content-length|set-cookie|x-request-id|cf-ray|x-timer|x-served-by):.*");
    private static final int LEAST = 4;
    private static final int MOST = 160;

    public static Highlight of(Finding f, Exchange x) { return x == null ? NONE : new Highlight(inRequest(f, x.req()), inResponse(f, x)); }

    private static String inRequest(Finding f, Req r) {
        for (String name : f.names()) {
            String s = inRequest(f, Marker.nameOf(name), r);
            if (!s.isEmpty()) return s;
        }
        return !f.marker().isEmpty() && r.contains(f.marker()) ? f.marker() : "";
    }

    private static String inRequest(Finding f, String name, Req r) {
        String q = Pattern.quote(name);
        String header = r.headerLines().stream().filter(l -> l.regionMatches(true, 0, name + ":", 0, name.length() + 1)).findFirst().orElse("");
        String url = find("(?<=[?&;])" + q + "(=[^&;\\s]*)?(?=[&;\\s]|$)", r.target());
        String body = find("(?<=^|&)" + q + "=[^&\\s]*|\"" + q + "\"\\s*:\\s*(\"[^\"]*\"|[^,}\\s]*)|<" + q + "[ >][^<]*", r.body());
        String cookie = r.headerLines().stream().filter(l -> l.regionMatches(true, 0, "cookie:", 0, 7)).map(l -> find("(?<=[ ;:])" + q + "=[^;]*", l)).filter(s -> !s.isEmpty()).findFirst().orElse("");
        List<String> order = switch (f.kind()) {
            case HEADER -> List.of(header);
            case COOKIE -> List.of(cookie);
            case BODY -> List.of(body);
            case FAT_GET -> List.of(body, url);
            default -> List.of(url, header, body, cookie);
        };
        return order.stream().filter(s -> !s.isEmpty()).findFirst().orElse("");
    }

    private static String find(String regex, String in) {
        Matcher m = Pattern.compile(regex).matcher(in);
        return m.find() ? m.group() : "";
    }

    /** Gia tri da gui hien lai trong response. Sau marker thuong con mot doan ngau nhien, phai lay ca doan do. */
    static String value(Finding f, Exchange x) {
        if (x == null || !x.resp().ok() || f.marker().isEmpty() || !x.resp().contains(f.marker())) return "";
        String all = find(Pattern.quote(f.marker()) + "[A-Za-z0-9]*", x.resp().text());
        return all.isEmpty() ? f.marker() : all;
    }

    private static String inResponse(Finding f, Exchange x) {
        Resp r = x.resp();
        if (!r.ok()) return "";
        String value = value(f, x);
        if (!value.isEmpty()) return value;
        if (f.normal() == null || !f.normal().resp().ok()) return "";
        Resp was = f.normal().resp();
        if (was.status() != r.status()) return r.head().lines().findFirst().orElse("");
        String head = r.headerLines().stream().filter(l -> !was.headerLines().contains(l) && !NOISE.matcher(l).matches()).findFirst().orElse("");
        // trang lon thi so sanh lau, nguoi dung da co man hinh Compare
        String line = !Comparison.quick(f.normal(), x) ? "" : LineDiff.of(was.body(), r.body()).stream().filter(l -> l.mark() == '+').map(l -> l.text().strip())
                .filter(t -> t.length() >= LEAST && !was.body().contains(t)).findFirst().orElse("");
        return line.isEmpty() ? head : line.length() > MOST ? line.substring(0, MOST) : line;
    }
}
