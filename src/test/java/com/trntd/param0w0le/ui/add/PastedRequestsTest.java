package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PastedRequestsTest {

    @Test
    void readsAFullRequest() throws Exception {
        Req r = PastedRequests.read("POST /v2/a?x=1 HTTP/2\nHost: shop.test:8443\nContent-Type: application/json\n\n{\"a\":1}\n", true).get(0);
        assertEquals(new Service("shop.test", 8443, true), r.service());
        assertEquals("/v2/a", r.path());
        assertEquals("application/json", r.header("Content-Type"));
        assertEquals("{\"a\":1}", r.body());
        assertEquals("7", r.header("Content-Length"));
    }

    @Test
    void readsOneUrlPerLine() throws Exception {
        List<Req> l = PastedRequests.read("https://a.test/x?q=1\n\nhttp://b.test:81\n", true);
        assertEquals(2, l.size());
        assertEquals("/x?q=1", l.get(0).target());
        assertEquals(new Service("b.test", 81, false), l.get(1).service());
        assertEquals("/", l.get(1).path());
        assertEquals("b.test:81", l.get(1).header("Host"));
    }

    @Test
    void saysWhatIsWrong() {
        assertTrue(assertThrows(Bad.class, () -> PastedRequests.read("hello", true)).getMessage().contains("GET /search"));
        assertTrue(assertThrows(Bad.class, () -> PastedRequests.read("GET / HTTP/1.1\nA: b", true)).getMessage().contains("Host"));
        assertThrows(Bad.class, () -> PastedRequests.read("https://a.test/x\nnot a url", true));
    }
}
