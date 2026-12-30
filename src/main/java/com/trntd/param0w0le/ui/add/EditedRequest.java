package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Doc request goc nguoi dung vua sua. May chu nhan request thi khong doi duoc. */
final class EditedRequest {

    private static final Pattern GAP = Pattern.compile("\r?\n\r?\n");
    private static final String FIRST = "[A-Za-z][\\w-]* +(/|\\*|(?i:https?://))\\S*( +HTTP/\\S+)?";

    private EditedRequest() { }

    /** Than request giu dung tung byte. Tra ve chinh request cu neu chua sua gi. */
    static Req read(Req was, byte[] now) throws Bad {
        String t = new String(now, StandardCharsets.ISO_8859_1);
        if (t.equals(was.text())) return was;
        t = t.stripLeading();
        Matcher gap = GAP.matcher(t);
        boolean split = gap.find();
        String head = (split ? t.substring(0, gap.start()) : t).strip();
        String body = split ? t.substring(gap.end()) : "";
        if (!head.lines().findFirst().orElse("").strip().matches(FIRST)) {
            throw new Bad("Start with a method and a path, such as GET /search HTTP/1.1.");
        }
        Req r = Req.parse(was.service(), String.join("\r\n", head.lines().toList()) + "\r\n\r\n");
        String host = was.header("Host");
        if (host != null && !host.equalsIgnoreCase(r.header("Host"))) throw new Bad("Keep the header Host: " + host + ". To scan another host, use Add APIs.");
        // gui theo tung khuc thi khong co Content-Length, them vao la request hong
        if (r.header("Transfer-Encoding") != null) return r.withBodyKeepingLength(body);
        return body.isEmpty() && r.header("Content-Length") == null ? r : r.withBody(body);
    }
}
