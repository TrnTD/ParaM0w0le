package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.RequestOptions;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.internal.MontoyaObjectFactory;
import burp.api.montoya.internal.ObjectFactoryLocator;
import burp.api.montoya.scanner.audit.issues.AuditIssue;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Phan tao doi tuong cua Montoya, binh thuong do Burp cung cap. */
final class FakeMontoya {

    private FakeMontoya() { }

    /** Han cho cua request gan nhat, tinh bang ms. */
    static volatile long waited;

    private static RequestOptions options() {
        RequestOptions[] me = new RequestOptions[1];
        return me[0] = Stub.of(RequestOptions.class).on("withHttpMode", a -> me[0]).on("withResponseTimeout", a -> {
            waited = (long) a[0];
            return me[0];
        }).make();
    }

    static void install() {
        ObjectFactoryLocator.FACTORY = Stub.of(MontoyaObjectFactory.class)
                .on("byteArray", a -> bytes(a[0] instanceof String s ? s.getBytes(StandardCharsets.ISO_8859_1) : (byte[]) a[0]))
                .on("requestOptions", a -> options())
                .on("httpService", a -> service((String) a[0], (int) a[1], (boolean) a[2]))
                .on("httpHeader", a -> Stub.of(HttpHeader.class).give("name", a[0]).give("value", a[1]).give("toString", a[0] + ": " + a[1]).make())
                .on("httpRequest", a -> a.length == 0 ? request(service("", 80, false), new byte[0]) : request((HttpService) a[0], ((ByteArray) a[1]).getBytes()))
                .on("http2Request", a -> http2((HttpService) a[0], (List<?>) a[1], (ByteArray) a[2]))
                .on("httpResponse", a -> response(a.length == 0 ? new byte[0] : ((ByteArray) a[0]).getBytes()))
                .on("httpRequestResponse", a -> pair((HttpRequest) a[0], (HttpResponse) a[1]))
                .on("requestResult", a -> Stub.of(RequestToBeSentAction.class).give("request", a[0]).make())
                .on("auditIssue", a -> Stub.of(AuditIssue.class).give("name", a[0]).give("detail", a[1]).give("baseUrl", a[3])
                        .give("severity", a[4]).give("requestResponses", a[9]).make())
                .make();
    }

    static ByteArray bytes(byte[] b) { return Stub.of(ByteArray.class).give("getBytes", b).give("length", b.length).make(); }

    static HttpService service(String host, int port, boolean secure) {
        return Stub.of(HttpService.class).give("host", host).give("port", port).give("secure", secure).make();
    }

    static Stub<HttpRequest> requestStub(HttpService s, byte[] raw) { return fill(Stub.of(HttpRequest.class), s, raw); }

    static <T extends HttpRequest> Stub<T> fill(Stub<T> stub, HttpService s, byte[] raw) {
        Req r = Req.parse(new Service(s.host(), s.port(), s.secure()), raw);
        return stub.give("httpService", s).give("toByteArray", bytes(raw)).give("method", r.method()).give("pathWithoutQuery", r.path())
                .on("contains", a -> r.contains((String) a[0])).on("headerValue", a -> r.header((String) a[0]));
    }

    static HttpRequest request(HttpService s, byte[] raw) {
        Stub<HttpRequest> stub = requestStub(s, raw);
        HttpRequest made = stub.make();
        stub.give("copyToTempFile", made);
        return made;
    }

    private static HttpRequest http2(HttpService s, List<?> headers, ByteArray body) {
        StringBuilder sb = new StringBuilder("HTTP2 / HTTP/2\r\nHost: x\r\n");
        for (Object h : headers) sb.append("h2-").append(h).append("\r\n");
        return request(s, (sb + "\r\n" + new String(body.getBytes(), StandardCharsets.ISO_8859_1)).getBytes(StandardCharsets.ISO_8859_1));
    }

    static HttpResponse response(byte[] raw) {
        Stub<HttpResponse> stub = Stub.of(HttpResponse.class).give("toByteArray", bytes(raw))
                .on("withRemovedHeader", a -> response(text(raw).replaceFirst("(?i)" + a[0] + ": [^\r]*\r\n", "").getBytes(StandardCharsets.ISO_8859_1)))
                .on("withBody", a -> response((text(raw).split("\r\n\r\n", 2)[0] + "\r\n\r\n" + text(((ByteArray) a[0]).getBytes())).getBytes(StandardCharsets.ISO_8859_1)));
        HttpResponse made = stub.make();
        stub.give("copyToTempFile", made);
        return made;
    }

    private static String text(byte[] b) { return new String(b, StandardCharsets.ISO_8859_1); }

    static HttpRequestResponse pair(HttpRequest q, HttpResponse r) {
        Stub<HttpRequestResponse> stub = Stub.of(HttpRequestResponse.class).give("request", q).give("response", r).give("hasResponse", r != null);
        HttpRequestResponse made = stub.make();
        stub.give("withAnnotations", made).give("copyToTempFile", made);
        return made;
    }
}
