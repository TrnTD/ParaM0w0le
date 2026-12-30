package com.trntd.param0w0le.ui.kit;

import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

/** Nut trong nhu duong dan: chi co chu gach chan. Dung cho viec phu nam ngay trong mot dong chu. */
public final class LinkButton extends JButton {

    private final KeyRing ring = new KeyRing(this);

    public LinkButton(String text, Runnable action) {
        putClientProperty("html.disable", Boolean.TRUE);
        setText(text);
        setFont(Look.font());
        setForeground(Palette.now().ink());
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(Look.pad(1, 1, 1, 1));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> action.run());
    }

    /** Nho va mau hong, de canh mot muc da doi. */
    public LinkButton small() {
        setFont(Look.font(-1));
        setForeground(Palette.now().accent());
        return this;
    }

    public void text(String t) { if (!t.equals(getText())) setText(t); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = Look.smooth(g);
        FontMetrics m = getFontMetrics(getFont());
        int y = (getHeight() - m.getHeight()) / 2 + m.getAscent() + 2;
        g2.setColor(getForeground());
        g2.drawLine(1, y, getWidth() - 2, y);
        if (ring.shown()) {
            g2.setColor(Palette.now().focus());
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 4, 4);
        }
        g2.dispose();
    }
}
