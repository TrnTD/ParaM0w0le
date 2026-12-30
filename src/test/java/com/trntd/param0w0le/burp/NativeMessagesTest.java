package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.Http;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import burp.api.montoya.utilities.CompressionUtils;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Raw;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Thu hien ra va gui di phai la ban tin goc cua Burp, khong phai ban dung lai tu chu. */
class NativeMessagesTest {

    private static final String PLAIN = "{\"debug\":true}";

    private final byte[] packed = packed();
    private final Unpacker unpacker = new Unpacker(Stub.of(CompressionUtils.class).on("decompress", a -> gunzip((ByteArray) a[0])).make());
    private HttpRequestResponse sent;

    NativeMessagesTest() { FakeMontoya.install(); }

    private static byte[] packed() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write("HTTP/1.1 200 OK\r\nContent-Encoding: gzip\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1));
            try (GZIPOutputStream z = new GZIPOutputStream(out)) { z.write(PLAIN.getBytes(StandardCharsets.UTF_8)); }
            return out.toByteArray();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static ByteArray gunzip(ByteArray b) {
        try (GZIPInputStream z = new GZIPInputStream(new ByteArrayInputStream(b.getBytes()))) {
            return FakeMontoya.bytes(z.readAllBytes());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private Exchange send() {
        Http http = Stub.of(Http.class).on("sendRequest", a ->
                sent = FakeMontoya.pair((burp.api.montoya.http.message.requests.HttpRequest) a[0], FakeMontoya.response(packed))).make();
        return new BurpTransport(http, unpacker, m -> { throw new AssertionError(m); }).send(Lab.get("/a?b=1"), false);
    }

    @Test
    void engineReadsPlainTextButTheOriginalIsKept() {
        Exchange e = send();
        assertEquals(PLAIN, e.resp().body());
        assertSame(sent, Messages.toBurp(e));
        assertArrayEquals(packed, Messages.toBurp(e).response().toByteArray().getBytes());
        Raw kept = e.keep();
        assertSame(sent, ((BurpRaw) kept).message());
        assertEquals(PLAIN, kept.read().resp().body());
        assertArrayEquals(packed, kept.responseBytes());
        assertEquals("/a?b=1", kept.read().req().target());
    }

    @Test
    void burpEditorsGetBurpMessages() {
        List<Object> request = new ArrayList<>();
        List<Object> response = new ArrayList<>();
        List<Object> search = new ArrayList<>();
        UserInterface ui = Stub.of(UserInterface.class)
                .give("createHttpRequestEditor", Stub.of(HttpRequestEditor.class).on("setRequest", a -> request.add(a[0])).on("setSearchExpression", a -> search.add(a[0])).make())
                .give("createHttpResponseEditor", Stub.of(HttpResponseEditor.class).on("setResponse", a -> response.add(a[0])).make()).make();
        BurpViewer viewer = new BurpViewer(ui, unpacker);
        viewer.show(send(), "debug");
        assertSame(sent.request(), request.get(0));
        assertEquals("HTTP/1.1 200 OK\r\n\r\n" + PLAIN, new String(((HttpResponse) response.get(0)).toByteArray().getBytes(), StandardCharsets.ISO_8859_1));
        assertEquals(List.of("debug"), search);
        viewer.show(null, "");
        assertEquals(2, request.size());
        assertEquals(2, response.size());
    }

    @Test
    void aRequestWithNoAnswerIsStillKept() {
        Exchange e = new BurpTransport(Stub.of(Http.class).make(), unpacker, m -> { }).send(Lab.get("/x"), false);
        assertNull(e.raw());
        assertEquals("/x", e.keep().read().req().target());
    }

    /** Han cho phai toi duoc Burp, khong thi mot request treo giu ca scan. */
    @Test
    void theWaitLimitIsPassedToBurp() {
        FakeMontoya.install();
        FakeMontoya.waited = 0;
        new BurpTransport(Stub.of(Http.class).make(), unpacker, m -> { throw new AssertionError(m); }).send(Lab.get("/x"), false, 3_000);
        assertEquals(3_000, FakeMontoya.waited);
    }
}
