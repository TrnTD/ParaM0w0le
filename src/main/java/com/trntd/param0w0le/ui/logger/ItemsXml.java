package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.kit.Shown;

import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.Locale;

/** Cung dinh dang voi "Save items" cua Burp, request va response nam nguyen trong base64. */
final class ItemsXml {

    static final String FOOT = "</items>\n";

    private ItemsXml() { }

    static String head() { return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<items burpVersion=\"\" exportTime=\"" + ZonedDateTime.now().withNano(0) + "\">\n"; }

    /** Doc tin nhan tu dia, nen chi goi o luong phu. */
    static String item(LoggedRequest r) {
        Exchange e = r.raw().read();
        boolean ok = e.resp().ok();
        StringBuilder sb = new StringBuilder("  <item>\n");
        tag(sb, "time", r.time().withNano(0).toString());
        tag(sb, "url", Shown.text(e.req().url()));
        tag(sb, "host", r.service().host());
        tag(sb, "port", String.valueOf(r.service().port()));
        tag(sb, "protocol", r.service().secure() ? "https" : "http");
        tag(sb, "method", r.method());
        tag(sb, "path", Shown.text(e.req().target()));
        sb.append("    <request base64=\"true\">").append(base64(e.req().bytes())).append("</request>\n");
        tag(sb, "status", ok ? String.valueOf(r.status()) : "");
        tag(sb, "responselength", ok ? String.valueOf(r.length()) : "");
        tag(sb, "mimetype", r.type());
        sb.append("    <response base64=\"true\">").append(base64(r.raw().responseBytes())).append("</response>\n");
        tag(sb, "comment", r.tag().note());
        tag(sb, "highlight", r.tag().mark() == Mark.NONE ? "" : r.tag().mark().label.toLowerCase(Locale.ROOT));
        tag(sb, "scan", r.kind().label);
        return sb.append("  </item>\n").toString();
    }

    private static String base64(byte[] raw) { return Base64.getEncoder().encodeToString(raw); }

    private static void tag(StringBuilder sb, String name, String value) {
        sb.append("    <").append(name).append('>').append(escape(value)).append("</").append(name).append(">\n");
    }

    /** Ky tu dieu khien khong duoc phep co mat trong XML, ke ca khi da ma hoa. */
    static String escape(String s) {
        return s.replaceAll("[^\\t\\n\\r\\x20-\\uD7FF\\uE000-\\uFFFD\\x{10000}-\\x{10FFFF}]", "\uFFFD")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\r", "&#13;");
    }
}
