package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.RequestEditor;

import java.awt.Component;
import java.util.Arrays;

/** Khung sua request cua chinh Burp: Pretty, Raw, Hex, tim kiem va menu chuot phai nhu o Repeater. */
final class BurpEditor implements RequestEditor {

    private final HttpRequestEditor editor;
    private byte[] original = {};
    /** Lan cuoi minh dat vao khung. Burp chi tinh la da sua khi khac ban nay. */
    private byte[] put = {};

    BurpEditor(UserInterface ui) { editor = ui.createHttpRequestEditor(); }

    @Override
    public Component view() { return editor.uiComponent(); }

    @Override
    public void show(Exchange e, byte[] typed) {
        HttpRequest r = Messages.toBurp(e).request();
        original = bytes(r);
        put = typed == null ? original : typed;
        editor.setRequest(typed == null ? r : HttpRequest.httpRequest(Messages.service(e.req().service()), ByteArray.byteArray(typed)));
    }

    @Override
    public byte[] typed() {
        byte[] now = editor.isModified() ? bytes(editor.getRequest()) : put;
        return Arrays.equals(now, original) ? null : now;
    }

    private static byte[] bytes(HttpRequest r) { return r == null ? new byte[0] : r.toByteArray().getBytes(); }
}
