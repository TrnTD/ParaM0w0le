package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.WidthSized;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Mot buoc kiem tra: dau tich khi buoc do cung co ket qua, gach ngang khi khong. */
final class CheckLine extends JPanel implements WidthSized {

    private static final int INDENT = 22;
    private static final int PAD = 4;

    private final boolean good;
    private final WrapText text;

    CheckLine(CheckNote c) {
        super(null);
        good = c.good();
        Palette p = Palette.now();
        text = new WrapText(c.text(), Look.font(), good ? p.ink() : p.soft());
        setOpaque(false);
        add(text);
        getAccessibleContext().setAccessibleName((good ? "Confirmed: " : "Not confirmed: ") + c.text());
    }

    @Override
    public int heightFor(int width) { return text.heightFor(width - INDENT) + 2 * PAD; }

    @Override
    public Dimension getPreferredSize() { return new Dimension(200, heightFor(getWidth() > 0 ? getWidth() : 400)); }

    @Override
    public void doLayout() { text.setBounds(INDENT, PAD, getWidth() - INDENT, getHeight() - 2 * PAD); }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(good ? Palette.now().ok() : Palette.now().soft());
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int y = PAD + getFontMetrics(text.getFont()).getHeight() / 2;
        if (good) g2.drawPolyline(new int[]{2, 6, 13}, new int[]{y, y + 4, y - 4}, 3); else g2.drawLine(3, y, 12, y);
        g2.dispose();
    }
}
