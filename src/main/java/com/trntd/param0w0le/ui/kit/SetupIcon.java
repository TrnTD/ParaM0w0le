package com.trntd.param0w0le.ui.kit;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Hai thanh keo: hinh cua viec chon scan. */
public final class SetupIcon implements Icon {

    public static final int SIZE = 16;

    /** Lay mau chu cua thanh phan chua no. */
    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) { paint(g, x, y, c.getForeground()); }

    public static void paint(Graphics g, int x, int y, Color color) {
        Graphics2D g2 = Look.smooth(g);
        g2.translate(x, y);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(1.5, 4.5, 7.2, 4.5));
        g2.draw(new Line2D.Double(11.8, 4.5, 14.5, 4.5));
        g2.draw(new Line2D.Double(1.5, 11.5, 4.2, 11.5));
        g2.draw(new Line2D.Double(8.8, 11.5, 14.5, 11.5));
        g2.draw(new Ellipse2D.Double(7.5, 2.5, 4, 4));
        g2.draw(new Ellipse2D.Double(4.5, 9.5, 4, 4));
        g2.dispose();
    }

    @Override
    public int getIconWidth() { return SIZE; }

    @Override
    public int getIconHeight() { return SIZE; }
}
