package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.util.Text;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Doc noi dung nguoi dung dan vao: mot request day du, vai lenh curl, hoac moi dong mot URL. */
final class PastedRequests {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{?[\\w.-]*}?}|<[\\w .-]+>");
    /** Dong dau la mot URL khong co http:// o truoc, vi du shop.test/v2/a. */
    private static final String BARE_URL = "(localhost|[\\w-]+(\\.[\\w-]+)+)(:\\d+)?(/\\S*)?";

    private PastedRequests() { }

    static List<Req> read(String text, boolean https) throws Bad {
        String t = text.strip();
        if (t.isEmpty()) return List.of();
        String first = t.lines().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#")).findFirst().orElse("");
        if (first.isEmpty()) return List.of();
        if (first.matches("(?i)(\\$ *)?curl(\\.exe)?\\s.*|(?i)curl")) return CurlCommand.read(t);
        if (first.matches("(?i)https?://.*") || first.matches(BARE_URL)) return urls(t, https);
        if (first.matches("[A-Za-z]+ +(/|\\*|(?i:https?://))\\S*( +HTTP/\\S+)?|[A-Za-z]+ +\\S+ +HTTP/\\S+")) return List.of(request(t.substring(t.indexOf(first)), first, https));
        throw new Bad("Can't read \"" + brief(first) + "\". Start with a method and a path, such as GET /search HTTP/1.1, or paste a curl command, or one URL per line.");
    }

    private static List<Req> urls(String text, boolean https) throws Bad {
        List<Req> out = new ArrayList<>();
        int n = 0;
        for (String line : text.lines().toList()) {
            n++;
            String l = line.strip();
            if (l.isEmpty() || l.startsWith("#")) continue;
            try {
                out.add(url("GET", l.matches("(?i)https?://.*") ? l : (https ? "https://" : "http://") + l));
            } catch (Bad e) {
                throw text.lines().count() == 1 ? e : new Bad("Line " + n + ": " + e.getMessage());
            }
        }
        return out;
    }

    private static Req request(String t, String first, boolean https) throws Bad {
        String[] parts = first.split(" +");
        String rest = t.substring(first.length()).replace("\r\n", "\n");
        int gap = rest.indexOf("\n\n");
        String head = gap < 0 ? rest : rest.substring(0, gap);
        String body = gap < 0 ? "" : rest.substring(gap + 2).replace("\n", "\r\n");
        String host = null;
        for (String l : head.lines().toList()) if (l.toLowerCase().startsWith("host:")) host = l.substring(5).strip();
        // request chep tu proxy co ca URL o dong dau
        if (parts[1].matches("(?i)https?://.*")) {
            Req u = url(parts[0], parts[1]);
            String raw = parts[0].toUpperCase() + " " + u.target() + " HTTP/1.1" + head.replace("\n", "\r\n") + "\r\n\r\n";
            Req r = Req.parse(u.service(), latin1(raw));
            return body(host == null ? r.withHeader("Host", u.header("Host")) : r, body);
        }
        if (host == null || host.isEmpty()) throw new Bad("Add a Host header, so the scan knows where to send the request.");
        if (!parts[1].startsWith("/") && !parts[1].equals("*")) throw new Bad("The path has to start with a slash: " + brief(parts[1]));
        String raw = parts[0].toUpperCase() + " " + parts[1] + " " + (parts.length > 2 ? parts[2] : "HTTP/1.1") + head.replace("\n", "\r\n") + "\r\n\r\n";
        return body(Req.parse(service(host, https), latin1(raw)), body);
    }

    private static Req body(Req r, String body) { return body.isEmpty() ? r : r.withBody(latin1(body)); }

    private static Service service(String host, boolean https) throws Bad {
        int c = host.lastIndexOf(':');
        boolean port = c > 0 && host.substring(c + 1).matches("\\d{1,5}");
        if (port && Integer.parseInt(host.substring(c + 1)) > 65_535) throw new Bad("The port in the Host header is too large.");
        return port ? new Service(host.substring(0, c), Integer.parseInt(host.substring(c + 1)), https) : new Service(host, https ? 443 : 80, https);
    }

    /** Request toi thieu cho mot URL. */
    static Req url(String method, String text) throws Bad {
        Matcher hole = PLACEHOLDER.matcher(text);
        if (hole.find()) throw new Bad("Replace " + brief(hole.group()) + " with a real value: " + brief(text));
        URI u;
        try {
            u = URI.create(escape(text));
        } catch (IllegalArgumentException e) {
            throw new Bad("This isn't a valid URL: " + brief(text));
        }
        if (u.getHost() == null || u.getPort() > 65_535) throw new Bad("This isn't a valid URL: " + brief(text));
        boolean https = u.getScheme().equalsIgnoreCase("https");
        String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
        String target = u.getRawQuery() == null ? path : path + "?" + u.getRawQuery();
        String host = u.getPort() < 0 ? u.getHost() : u.getHost() + ":" + u.getPort();
        Service s = new Service(u.getHost(), u.getPort() < 0 ? https ? 443 : 80 : u.getPort(), https);
        return Req.parse(s, latin1(method.toUpperCase() + " " + target + " HTTP/1.1\r\nHost: " + host + "\r\nAccept: */*\r\nUser-Agent: Mozilla/5.0\r\n\r\n"));
    }

    /** Trinh duyet va curl nhan ca nhung ky tu ma URI cua Java khong chiu. */
    private static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (" \"|\\^`[]{}<>".indexOf(c) >= 0) sb.append(String.format("%%%02X", (int) c)); else sb.append(c);
        }
        return sb.toString();
    }

    private static String brief(String s) { return s.length() > 80 ? Text.cut(s, 80) + "…" : s; }

    /** Engine dung chuoi 1 byte 1 ky tu, con chu dan vao co the la tieng Viet. */
    static String latin1(String s) { return new String(s.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1); }
}
