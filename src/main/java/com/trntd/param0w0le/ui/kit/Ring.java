package com.trntd.param0w0le.ui.kit;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** Vong tron tien do: moi mau mot tinh trang, do dai theo so luong. */
public final class Ring {

    public record Part(Color color, int count) { }

    /** Khe ho giua hai mau, tinh bang pixel. */
    private static final double GAP = 1.6;

    private Ring() { }

    /** empty: mau cua vong khi chua co gi de dem. */
    public static void paint(Graphics g, int x, int y, int size, int thick, List<Part> parts, Color empty) {
        Graphics2D g2 = Look.smooth(g);
        double r = (size - thick) / 2.0;
        double left = x + thick / 2.0;
        double top = y + thick / 2.0;
        g2.setStroke(new BasicStroke(thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        int all = parts.stream().mapToInt(Part::count).sum();
        if (all == 0 || parts.size() == 1) {
            g2.setColor(all == 0 ? empty : parts.get(0).color);
            g2.draw(new Ellipse2D.Double(left, top, 2 * r, 2 * r));
        } else {
            double hole = Math.toDegrees(GAP / r);
            double at = 90;
            for (Part p : parts) {
                double turn = 360.0 * p.count / all;
                g2.setColor(p.color);
                g2.draw(new Arc2D.Double(left, top, 2 * r, 2 * r, at - hole / 2, -Math.max(1, turn - hole), Arc2D.OPEN));
                at -= turn;
            }
        }
        g2.dispose();
    }
}
