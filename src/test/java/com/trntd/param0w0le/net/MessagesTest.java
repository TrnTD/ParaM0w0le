package com.trntd.param0w0le.net;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class MessagesTest {

    private static final Service S = new Service("a.test", 443, true);

    @Test
    void keepsRequestByteForByte() {
        String raw = "POST /a?b=1 HTTP/1.1\r\nHost: a.test\r\nX-Odd : 1\r\nContent-Length: 3\r\n\r\n\u00ff\u0000x";
        assertEquals(raw, Req.parse(S, raw).text());
    }

    @Test
    void editsHeadersAndBody() {
        Req r = Req.parse(S, "POST /a HTTP/1.1\r\nHost: a.test\r\nContent-Length: 3\r\n\r\nabc").withBody("hello").withHeader("host", "b.test");
        assertEquals("5", r.header("content-length"));
        assertEquals("b.test", r.header("Host"));
        assertEquals("/a?x=1&y=2", r.appendQuery("x=1").appendQuery("y=2").target());
        assertEquals("/a.jpg?x=1", r.appendQuery("x=1").appendPath(".jpg").target());
        assertNull(r.withoutHeader("Host").header("Host"));
    }

    @Test
    void readsResponse() {
        Resp r = Resp.parse("HTTP/1.1 404 Not Found\r\nContent-Type: text/html; charset=utf-8\r\n\r\n<p>", 12);
        assertEquals(404, r.status());
        assertEquals("text/html", r.contentType());
        assertEquals("<p>", r.body());
        assertFalse(Resp.parse("rubbish", 0).ok());
    }
}
