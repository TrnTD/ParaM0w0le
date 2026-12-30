package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Doi qua lai giua kieu cua Burp va kieu cua minh. */
final class Messages {

    private Messages() { }

    static HttpService service(Service s) { return HttpService.httpService(s.host(), s.port(), s.secure()); }

    static Service service(HttpService s) { return new Service(s.host(), s.port(), s.secure()); }

    static HttpRequest toBurp(Req r) {
        boolean pseudo = r.headerLines().stream().anyMatch(l -> l.startsWith(":"));
        return pseudo ? http2(r) : HttpRequest.httpRequest(service(r.service()), ByteArray.byteArray(r.bytes()));
    }

    /** Khi request co san dong ":scheme" thi phai tu dung tung truong HTTP/2. */
    private static HttpRequest http2(Req r) {
        List<HttpHeader> out = new ArrayList<>();
        String scheme = r.header(":scheme") == null ? "https" : r.header(":scheme");
        String host = r.header("Host") == null ? r.service().host() : r.header("Host");
        out.add(HttpHeader.httpHeader(":method", r.method()));
        out.add(HttpHeader.httpHeader(":path", r.target()));
        out.add(HttpHeader.httpHeader(":scheme", scheme));
        out.add(HttpHeader.httpHeader(":authority", host));
        for (String line : r.headerLines()) {
            int c = line.indexOf(':', 1);
            String name = c < 0 ? line : line.substring(0, c).toLowerCase(Locale.ROOT);
            if (line.startsWith(":") || name.equals("host") || name.equals("connection")) continue;
            out.add(HttpHeader.httpHeader(name, c < 0 ? "" : line.substring(c + 1).strip()));
        }
        return HttpRequest.http2Request(service(r.service()), out, ByteArray.byteArray(r.body().getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)));
    }

    /** Dung dung ban goc neu con, chi dung lai tu chu khi khong co. */
    static HttpRequestResponse toBurp(Exchange e) {
        if (e.raw() instanceof BurpRaw b) return b.message();
        HttpResponse resp = e.resp().ok() ? HttpResponse.httpResponse(ByteArray.byteArray(e.resp().bytes())) : HttpResponse.httpResponse();
        return HttpRequestResponse.httpRequestResponse(toBurp(e.req()), resp);
    }

    static Req req(HttpRequest r) { return Req.parse(service(r.httpService()), r.toByteArray().getBytes()); }

    static Exchange exchange(HttpRequestResponse x, Unpacker unpacker) {
        return new BurpRaw(x, unpacker, 0).read();
    }
}
