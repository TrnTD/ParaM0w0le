package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Doc request goc vua sua, may chu nhan request thi khong doi duoc. */
class EditedRequestTest {

    private static Req read(Req was, String now) throws Bad { return EditedRequest.read(was, now.getBytes(StandardCharsets.ISO_8859_1)); }

    private static String wrong(String now) { return assertThrows(Bad.class, () -> read(Lab.get("/a"), now)).getMessage(); }

    @Test
    void savingWithoutAChangeKeepsTheVerySameRequest() throws Bad {
        Req r = Lab.post("/a", "text/plain", "one\r\ntwo\u0000\u00ff");
        assertSame(r, EditedRequest.read(r, r.bytes()));
    }

    @Test
    void theBodyKeepsEveryByteAndItsLengthFollows() throws Bad {
        Req was = Lab.post("/a", "text/plain", "one\r\ntwo\n\n\u0000\u00ff");
        Req now = read(was, was.text().replace("two", "three").replace("POST /a", "PUT /b?x=1"));
        assertEquals("PUT", now.method());
        assertEquals("/b?x=1", now.target());
        assertEquals("one\r\nthree\n\n\u0000\u00ff", now.body());
        assertEquals(String.valueOf(now.body().length()), now.header("Content-Length"));
        assertEquals(Lab.SHOP, now.service());
    }

    /** Dan mot dong header voi xuong dong kieu Unix thi van la request dung. */
    @Test
    void pastedLineEndingsAreFixedInTheHeadersOnly() throws Bad {
        Req now = read(Lab.get("/a"), "GET /a HTTP/1.1\r\nHost: www.shop.test\nCookie: s=new\n\nx\ny");
        assertEquals("s=new", now.header("Cookie"));
        assertEquals("x\ny", now.body());
        assertEquals("GET /a HTTP/1.1\r\nHost: www.shop.test\r\nCookie: s=new\r\nContent-Length: 3\r\n\r\nx\ny", now.text());
    }

    @Test
    void aChunkedBodyGetsNoLength() throws Bad {
        Req was = Lab.get("/a", "Transfer-Encoding: chunked");
        assertNull(read(was, was.text() + "1\r\na\r\n0\r\n\r\n").header("Content-Length"));
    }

    @Test
    void saysWhatIsWrong() {
        String first = "Start with a method and a path, such as GET /search HTTP/1.1.";
        assertEquals(first, wrong("hello"));
        assertEquals(first, wrong(""));
        assertEquals("Keep the header Host: www.shop.test. To scan another host, use Add APIs.", wrong(Lab.get("/a").text().replace("www.shop.test", "evil.test")));
        assertThrows(Bad.class, () -> read(Lab.get("/a"), Lab.get("/a").text().replace("Host: www.shop.test\r\n", "")));
    }
}
