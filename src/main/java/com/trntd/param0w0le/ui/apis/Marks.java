package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Tone;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Cac hinh nho trong bang API: mui ten, ba cham, nen khi dua chuot vao. */
final class Marks {

    private Marks() { }

    /** Mui ten gap mo nhom, 10 x 10. */
    static void chevron(Graphics2D g, int x, int y, boolean open, Color c) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(c);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D p = new Path2D.Double();
        if (open) line(p, x + 1.5, y + 3, x + 5, y + 7, x + 8.5, y + 3); else line(p, x + 3, y + 1.5, x + 7, y + 5, x + 3, y + 8.5);
        g2.draw(p);
        g2.dispose();
    }

    private static void line(Path2D p, double... at) {
        p.moveTo(at[0], at[1]);
        for (int i = 2; i < at.length; i += 2) p.lineTo(at[i], at[i + 1]);
    }

    /** Tam giac nho o giua o r. */
    static void triangle(Graphics2D g, Rectangle r, boolean up, Color c) {
        Graphics2D g2 = Look.smooth(g);
        double x = r.getCenterX();
        double y = r.getCenterY();
        int d = up ? 1 : -1;
        Path2D p = new Path2D.Double();
        line(p, x, y - 3 * d, x + 4.5, y + 3 * d, x - 4.5, y + 3 * d);
        p.closePath();
        g2.setColor(c);
        g2.fill(p);
        g2.dispose();
    }

    static void dots(Graphics2D g, Rectangle r, Color c) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(c);
        for (int i = -1; i <= 1; i++) g2.fill(new Ellipse2D.Double(r.getCenterX() + i * 5 - 1.5, r.getCenterY() - 1.5, 3, 3));
        g2.dispose();
    }

    /** Tay cam sau cham o dau dong, cho biet dong nay keo duoc. mid: giua dong chu. */
    static void grip(Graphics2D g, int mid, Color c) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(c);
        for (int i = 0; i < 6; i++) g2.fill(new Ellipse2D.Double(8 + i % 2 * 5, mid - 6.2 + i / 2 * 5, 2.4, 2.4));
        g2.dispose();
    }

    static Color gripColor(boolean row, boolean here) { return here ? Tone.ROSE.strong() : row ? Palette.now().soft() : Palette.now().off(); }

    static void glow(Graphics2D g, Rectangle r) { glow(g, r, Tone.ROSE.tint(true)); }

    static void glow(Graphics2D g, Rectangle r, Color c) {
        g.setColor(c);
        g.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
    }
}
