package com.trntd.param0w0le.ui.kit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Hinh tren cac nut chay, 16 x 16. CHOOSE: tam giac rong, chua co gi de chay. */
public enum RunIcon {
    PLAY, PAUSE, STOP, AGAIN, CHOOSE;

    public static final int SIZE = 16;

    public void paint(Graphics g, int x, int y, Color color) {
        Graphics2D g2 = Look.smooth(g);
        g2.translate(x, y);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (this) {
            case PLAY -> {
                Path2D p = shape(5, 3, 13, 8, 5, 13);
                g2.fill(p);
                g2.draw(p);
            }
            case CHOOSE -> g2.draw(shape(5, 3, 13, 8, 5, 13));
            case PAUSE -> {
                g2.fill(new RoundRectangle2D.Double(3.5, 2.5, 3.4, 11, 1.5, 1.5));
                g2.fill(new RoundRectangle2D.Double(9.1, 2.5, 3.4, 11, 1.5, 1.5));
            }
            case STOP -> g2.fill(new RoundRectangle2D.Double(3, 3, 10, 10, 2.5, 2.5));
            case AGAIN -> {
                g2.draw(new Arc2D.Double(3, 3, 10, 10, 50, 300, Arc2D.OPEN));
                Path2D p = new Path2D.Double();
                p.moveTo(11.9, 1.4);
                p.lineTo(11.6, 4.4);
                p.lineTo(8.6, 4.1);
                g2.draw(p);
            }
        }
        g2.dispose();
    }

    private static Path2D shape(double... at) {
        Path2D p = new Path2D.Double();
        p.moveTo(at[0], at[1]);
        for (int i = 2; i < at.length; i += 2) p.lineTo(at[i], at[i + 1]);
        p.closePath();
        return p;
    }
}
