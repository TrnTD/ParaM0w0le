package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Service;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurlCommandTest {

    private static Req one(String text) throws Exception {
        List<Req> l = PastedRequests.read(text, true);
        assertEquals(1, l.size());
        return l.get(0);
    }

    private static String error(String text) { return assertThrows(Bad.class, () -> PastedRequests.read(text, true)).getMessage(); }

    @Test
    void readsWhatChromeCopiesForBash() throws Exception {
        Req r = one("curl 'https://shop.test/v2/a?x=1&y=2' \\\n  -X 'PUT' \\\n  -H 'accept: */*' \\\n  -b 'sid=1; t=2' \\\n  --data-raw $'{\"a\":\"it\\'s\\u0021\\n\"}' \\\n  --compressed");
        assertEquals("PUT", r.method());
        assertEquals("/v2/a?x=1&y=2", r.target());
        assertEquals("sid=1; t=2", r.header("Cookie"));
        assertEquals("{\"a\":\"it's!\n\"}", r.body());
        assertEquals("" + r.body().length(), r.header("Content-Length"));
    }

    @Test
    void readsWhatChromeCopiesForCmd() throws Exception {
        Req r = one("curl ^\"https://shop.test/v2/a?x=1^&y=2^\" ^\r\n  -H ^\"content-type: application/json^\" ^\r\n  --data-raw ^\"^{^\\^\"a^\\^\":1^}^\"");
        assertEquals("/v2/a?x=1&y=2", r.target());
        assertEquals("POST", r.method());
        assertEquals("application/json", r.header("Content-Type"));
        assertEquals("{\"a\":1}", r.body());
    }

    @Test
    void readsShortOptionsAndSeveralCommands() throws Exception {
        List<Req> l = PastedRequests.read("$ curl -sSkXDELETE http://a.test:81/x -o out.txt\n# note\ncurl -G b.test/s -d q=1 -d 'r=2' && curl -u me:pw https://c.test/?a=1&b=2", true);
        assertEquals(3, l.size());
        assertEquals("DELETE", l.get(0).method());
        assertEquals(new Service("a.test", 81, false), l.get(0).service());
        assertEquals("/s?q=1&r=2", l.get(1).target());
        assertEquals("GET", l.get(1).method());
        assertTrue(l.get(1).body().isEmpty());
        assertEquals("Basic bWU6cHc=", l.get(2).header("Authorization"));
        assertEquals("/?a=1&b=2", l.get(2).target());
    }

    @Test
    void formDataAndJsonGetTheRightType() throws Exception {
        assertEquals("application/x-www-form-urlencoded", one("curl https://a.test -d a=1 -d b=2").header("Content-Type"));
        assertEquals("a=1&b=2", one("curl https://a.test -d a=1 -d b=2").body());
        assertEquals("application/json", one("curl https://a.test --json '{}'").header("Content-Type"));
        assertNull(one("curl https://a.test -H 'Accept:'").header("Accept"));
    }

    @Test
    void saysWhyACommandCannotBeRead() {
        assertTrue(error("curl 'https://a.test").contains("never closed"));
        assertTrue(error("curl -H 'a: b'").contains("no URL"));
        assertTrue(error("curl https://a.test -d @body.json").contains("file"));
        assertTrue(error("curl https://a.test -F a=b").contains("-F"));
        assertTrue(error("curl https://a.test\n-H 'a: b'").contains("backslash"));
        assertTrue(error("curl https://a.test -H").contains("needs a value"));
    }

    @Test
    void otherTextGetsAHelpfulAnswer() throws Exception {
        assertTrue(error("hello there").contains("curl"));
        assertTrue(error("https://a.test/x\nhttps://a.test/{id}").startsWith("Line 2: Replace {id}"));
        assertEquals("/v2/a", one("shop.test/v2/a").path());
        assertEquals("/a?q=%7B%22x%22:1%7D", one("https://a.test/a?q={\"x\":1}").target());
        Req proxy = one("GET http://a.test:8080/x HTTP/1.1\nHost: a.test:8080\nA: b\n\n");
        assertEquals(new Service("a.test", 8080, false), proxy.service());
        assertEquals("/x", proxy.target());
        assertEquals("b", proxy.header("A"));
    }
}
