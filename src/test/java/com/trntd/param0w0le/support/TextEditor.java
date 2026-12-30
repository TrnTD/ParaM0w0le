package com.trntd.param0w0le.support;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.RequestEditor;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JTextArea;
import java.awt.Component;
import java.nio.charset.StandardCharsets;

/** Thay cho khung sua cua Burp, vi khung that chi co trong Burp. Dem so lan bi dat lai noi dung. */
public final class TextEditor extends JTextArea implements RequestEditor {

    private final Component view;
    private String original = "";
    public int shown;

    TextEditor() {
        setFont(Look.code());
        setBackground(Palette.now().raise());
        setForeground(Palette.now().ink());
        setCaretColor(Palette.now().ink());
        setLineWrap(true);
        setBorder(Look.pad(8, 10, 8, 10));
        view = Look.scroll(this, Palette.now().raise());
    }

    @Override
    public Component view() { return view; }

    @Override
    public void show(Exchange e, byte[] typed) {
        shown++;
        original = lines(e.req().bytes());
        setText(typed == null ? original : lines(typed));
        setCaretPosition(0);
    }

    private static String lines(byte[] b) { return new String(b, StandardCharsets.ISO_8859_1).replace("\r\n", "\n"); }

    @Override
    public byte[] typed() { return getText().equals(original) ? null : getText().replace("\n", "\r\n").getBytes(StandardCharsets.ISO_8859_1); }
}
