package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** Cham tinh trang cua mot API, cung mau voi vong tien do. Chua chay thi cham rong, nen khong can phan biet bang mau. faded: khong API nao o tinh trang nay. */
record Dot(Tally.Part part, boolean faded) implements Icon {

    static final int SIZE = 10;
    /** Cho cho cham va khoang trong sau no, truoc chu cua cot Scans. */
    static final int ROOM = SIZE + 7;

    Dot(Tally.Part part) { this(part, false); }

    void paint(Graphics g, int x, int y) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(faded ? Palette.now().off() : part == Tally.Part.IDLE ? Palette.now().soft() : part.color());
        if (part == Tally.Part.IDLE) {
            g2.setStroke(new BasicStroke(1.7f));
            g2.draw(new Ellipse2D.Double(x + 1, y + 1, SIZE - 2, SIZE - 2));
        } else {
            g2.fill(new Ellipse2D.Double(x, y, SIZE, SIZE));
        }
        g2.dispose();
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) { paint(g, x, y); }

    @Override
    public int getIconWidth() { return SIZE; }

    @Override
    public int getIconHeight() { return SIZE; }
}
