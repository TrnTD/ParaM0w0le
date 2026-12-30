package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Sua request bang khung cua chinh Burp, khong phai o chu tu ve. */
class BurpEditorTest {

    private HttpRequest inside;
    private boolean modified;
    private int options = -1;

    private BurpEditor open() {
        FakeMontoya.install();
        HttpRequestEditor e = Stub.of(HttpRequestEditor.class).on("setRequest", a -> {
            inside = (HttpRequest) a[0];
            modified = false;
            return null;
        }).on("getRequest", a -> inside).on("isModified", a -> modified).make();
        return new BurpEditor(Stub.of(UserInterface.class).on("createHttpRequestEditor", a -> {
            options = ((Object[]) a[0]).length;
            return e;
        }).make());
    }

    private void type(Req r) {
        inside = Messages.toBurp(r);
        modified = true;
    }

    @Test
    void readsBackWhatWasTypedInBurpsOwnEditor() {
        BurpEditor b = open();
        assertEquals(0, options, "not read only");
        Req was = Lab.get("/a", "Cookie: s=old");
        Req now = Lab.get("/a", "Cookie: s=new");
        b.show(new Exchange(was, Resp.none()), null);
        assertArrayEquals(was.bytes(), inside.toByteArray().getBytes());
        assertNull(b.typed());
        type(now);
        assertArrayEquals(now.bytes(), b.typed());
        type(was);
        assertNull(b.typed(), "typed back to what it was");
    }

    /** Quay lai API dang sua do: Burp bao la chua sua, nhung no van khac request goc. */
    @Test
    void anUnsavedRequestIsStillUnsavedWhenItOpensAgain() {
        BurpEditor b = open();
        Req now = Lab.get("/a", "Cookie: s=new");
        b.show(new Exchange(Lab.get("/a", "Cookie: s=old"), Resp.none()), now.bytes());
        assertEquals("www.shop.test", inside.httpService().host());
        assertArrayEquals(now.bytes(), inside.toByteArray().getBytes());
        assertArrayEquals(now.bytes(), b.typed());
    }
}
