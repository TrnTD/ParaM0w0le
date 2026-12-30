package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

/** Doi lenh curl thanh request. Chi doc nhung tuy chon anh huong toi request, cac tuy chon khac bo qua. */
final class CurlCommand {

    /** Tuy chon co gia tri di kem nhung khong lam doi request. */
    private static final Set<String> SKIP_VALUE = Set.of("-o", "--output", "-m", "--max-time", "--connect-timeout", "-x", "--proxy", "-w", "--write-out",
            "--retry", "--retry-delay", "--retry-max-time", "--cacert", "--cert", "-E", "--key", "--resolve", "-c", "--cookie-jar", "--limit-rate", "-D", "--dump-header",
            "--ciphers", "--tls-max", "--interface", "-U", "--proxy-user", "--max-redirs", "--connect-to", "--stderr", "--trace", "--trace-ascii", "--dns-servers", "-K", "--config");
    /** Tuy chon mot chu co gia tri, co the viet lien nhu -XPOST. */
    private static final String SHORT_WITH_VALUE = "XHdbAeuFomxwEcDUKr";

    private final List<String[]> headers = new ArrayList<>();
    private final StringBuilder data = new StringBuilder();
    private String url;
    private String method;
    private String type;
    private boolean hasData;
    private boolean get;
    private boolean head;

    private CurlCommand() { }

    static List<Req> read(String text) throws Bad {
        List<Req> out = new ArrayList<>();
        // bo cac dong ghi chu va dau nhac "$ " chep tu man hinh lenh
        String t = text.lines().filter(l -> !l.strip().startsWith("#")).map(l -> l.replaceFirst("^\\s*\\$ +(?=curl)", "")).reduce("", (a, b) -> a + b + "\n");
        for (List<String> words : ShellWords.split(t)) {
            if (!words.get(0).matches("(?i)curl(\\.exe)?")) {
                throw new Bad("Only curl commands can be read here, this one starts with \"" + words.get(0) + "\". A line break inside a command needs a backslash before it.");
            }
            out.add(new CurlCommand().parse(words));
        }
        return out;
    }

    private Req parse(List<String> words) throws Bad {
        for (int i = 1; i < words.size(); i++) {
            String w = words.get(i);
            if (!w.startsWith("-") || w.equals("-")) {
                url(w);
                continue;
            }
            String name = w;
            String value = null;
            if (w.startsWith("--") && w.contains("=")) {
                name = w.substring(0, w.indexOf('='));
                value = w.substring(w.indexOf('=') + 1);
            } else if (!w.startsWith("--") && w.length() > 2) {
                // gop nhieu co ngan, vi du -sSkXPOST
                int k = 1;
                while (k < w.length() && SHORT_WITH_VALUE.indexOf(w.charAt(k)) < 0) flag("-" + w.charAt(k++));
                if (k == w.length()) continue;
                name = "-" + w.charAt(k);
                value = k + 1 < w.length() ? w.substring(k + 1) : null;
            }
            if (takesValue(name)) {
                if (value == null && i + 1 >= words.size()) throw new Bad("The curl option " + name + " needs a value.");
                option(name, value == null ? words.get(++i) : value);
            } else {
                flag(name);
            }
        }
        return build();
    }

    private static boolean takesValue(String name) {
        return SKIP_VALUE.contains(name) || name.length() == 2 && SHORT_WITH_VALUE.indexOf(name.charAt(1)) >= 0
                || Set.of("--request", "--header", "--cookie", "--user-agent", "--referer", "--user", "--url", "--json", "--form", "--form-string", "--range", "--oauth2-bearer").contains(name)
                || name.startsWith("--data");
    }

    private void url(String w) throws Bad {
        if (url != null) throw new Bad("This curl command has more than one URL. Put each URL in its own command.");
        url = w;
    }

    private void flag(String name) {
        if (name.equals("-G") || name.equals("--get")) get = true;
        if (name.equals("-I") || name.equals("--head")) head = true;
    }

    private void option(String name, String v) throws Bad {
        switch (name) {
            case "-X", "--request" -> method = v;
            case "--url" -> url(v);
            case "-H", "--header" -> header(v);
            case "-b", "--cookie" -> {
                if (!v.contains("=")) throw new Bad("This curl command reads cookies from a file. Paste the cookie values instead.");
                set("Cookie", v);
            }
            case "-A", "--user-agent" -> set("User-Agent", v);
            case "-e", "--referer" -> set("Referer", v);
            case "-r", "--range" -> set("Range", "bytes=" + v);
            case "-u", "--user" -> set("Authorization", "Basic " + Base64.getEncoder().encodeToString((v.contains(":") ? v : v + ":").getBytes(StandardCharsets.UTF_8)));
            case "--oauth2-bearer" -> set("Authorization", "Bearer " + v);
            case "--json" -> {
                data(v, "", true);
                type = "application/json";
            }
            case "-d", "--data", "--data-ascii", "--data-binary" -> data(v, "&", true);
            case "--data-raw" -> data(v, "&", false);
            case "--data-urlencode" -> {
                int eq = v.indexOf('=');
                if (eq < 0 && v.contains("@")) throw file();
                data((eq > 0 ? v.substring(0, eq + 1) : "") + URLEncoder.encode(v.substring(eq + 1), StandardCharsets.UTF_8), "&", false);
            }
            case "-F", "--form", "--form-string" -> throw new Bad("curl forms with -F can't be read. Send the request once through Burp and pick it from the site map.");
            default -> { }
        }
    }

    private static Bad file() { return new Bad("This curl command reads its body from a file. Paste the body itself instead."); }

    private void data(String v, String between, boolean files) throws Bad {
        if (files && v.startsWith("@")) throw file();
        if (hasData) data.append(between);
        data.append(v);
        hasData = true;
    }

    private void header(String line) {
        int c = line.indexOf(':');
        // "-H 'X-Empty;'" gui header rong, con "-H 'Accept:'" nghia la bo header do
        if (c < 0) {
            if (line.endsWith(";")) set(line.substring(0, line.length() - 1), "");
        } else {
            set(line.substring(0, c).strip(), line.substring(c + 1).strip());
        }
    }

    private void set(String name, String value) { headers.add(new String[]{name, value}); }

    private Req build() throws Bad {
        if (url == null) throw new Bad("This curl command has no URL.");
        String full = url.matches("(?i)https?://.*") ? url : "http://" + url;
        if (get && hasData) full += (full.contains("?") ? "&" : "?") + data;
        String m = method != null ? method : head ? "HEAD" : hasData && !get ? "POST" : "GET";
        if (!m.matches("[A-Za-z]+")) throw new Bad("This isn't an HTTP method: " + m);
        Req r = PastedRequests.url(m, full);
        for (String[] h : headers) {
            // HTTP/2 chep tu trinh duyet co the kem dong ":authority"
            if (h[0].startsWith(":") || h[0].equalsIgnoreCase("Content-Length")) continue;
            boolean host = h[0].equalsIgnoreCase("Host");
            if (h[1].isEmpty() && !host) r = r.withoutHeader(h[0]);
            else r = r.withHeader(h[0], PastedRequests.latin1(h[1]));
        }
        if (!hasData || get) return r;
        if (r.header("Content-Type") == null) r = r.withHeader("Content-Type", type == null ? "application/x-www-form-urlencoded" : type);
        return r.withBody(PastedRequests.latin1(data.toString()));
    }
}
