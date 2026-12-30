package com.trntd.param0w0le.ui.kit;

import javax.swing.JTextArea;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;

/** Doan chu tu xuong dong, chon va chep duoc. */
public final class WrapText extends JTextArea implements WidthSized {

    public WrapText(String text) { this(text, Look.font(), Palette.now().soft()); }

    public WrapText(String text, Font font, Color color) {
        super(text);
        setFont(font);
        setForeground(color);
        setLineWrap(true);
        setWrapStyleWord(true);
        setEditable(false);
        setFocusable(false);
        setOpaque(false);
        setBorder(null);
        setHighlighter(null);
        setCursor(null);
    }

    public void text(String t) {
        if (t.equals(getText())) return;
        setText(t);
        revalidate();
    }

    /** Con tro go an cua o chu nay cu keo khung cuon toi cho no moi khi chu vua hien, nen khong cho keo. */
    @Override
    public void scrollRectToVisible(Rectangle r) { }

    @Override
    public int heightFor(int width) {
        if (width <= 0) return super.getPreferredSize().height;
        Dimension old = getSize();
        setSize(width, Short.MAX_VALUE);
        int h = super.getPreferredSize().height;
        setSize(old);
        return h;
    }
}
