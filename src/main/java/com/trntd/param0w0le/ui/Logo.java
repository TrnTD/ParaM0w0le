package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** Con chuot chui ngoi len khoi mat dat. Mau rieng, khong theo bang mau, de ro tren ca nen sang va nen toi. */
final class Logo implements Icon {

    private static final Color FUR = new Color(0xb67c55);
    private static final Color MUZZLE = new Color(0xffe6d2);
    private static final Color NOSE = new Color(0xe84a72);
    private static final Color PAW = new Color(0xf7a8b4);
    private static final Color SOIL = new Color(0x7a4b30);
    private static final Color CLOD = new Color(0xa8744d);
    private static final Color DARK = new Color(0x2a1810);

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = Look.smooth(g);
        g2.translate(x, y);
        // than ngan va rong, ma phinh ra o duoi cho tron va beo
        Path2D body = new Path2D.Double();
        body.moveTo(9, 26);
        body.curveTo(3, 21, 5, 0.5, 23, 0.5);
        body.curveTo(41, 0.5, 43, 21, 37, 26);
        body.closePath();
        g2.setColor(FUR);
        g2.fill(body);
        oval(g2, MUZZLE, 23, 15.5, 17, 10);
        oval(g2, NOSE, 23, 12.4, 8.6, 6);
        oval(g2, Color.WHITE, 21.3, 11.2, 2.2, 1.5);
        eye(g2, 14.8);
        eye(g2, 31.2);
        ground(g2);
        paw(g2, 12.5);
        paw(g2, 33.5);
        g2.dispose();
    }

    /** U dat che phan duoi than, hai chan bam len mep nen trong nhu dang treo len. */
    private static void ground(Graphics2D g) {
        Path2D soil = new Path2D.Double();
        soil.moveTo(0, 30);
        soil.curveTo(2, 25, 6, 22.5, 11, 22.5);
        soil.curveTo(17, 22.5, 18, 24, 23, 24);
        soil.curveTo(28, 24, 29, 22.5, 35, 22.5);
        soil.curveTo(40, 22.5, 44, 25, 46, 30);
        soil.closePath();
        g.setColor(SOIL);
        g.fill(soil);
        oval(g, CLOD, 6.5, 27.4, 3, 1.8);
        oval(g, CLOD, 20, 27, 3.4, 1.8);
        oval(g, CLOD, 27, 28, 2.4, 1.5);
        oval(g, CLOD, 40, 27.2, 3, 1.8);
    }

    private static void eye(Graphics2D g, double x) {
        oval(g, DARK, x, 9.6, 4, 4.4);
        oval(g, Color.WHITE, x + 0.7, 8.7, 1.4, 1.4);
    }

    private static void paw(Graphics2D g, double x) {
        oval(g, PAW, x, 22.4, 9, 6);
        g.setColor(NOSE);
        g.setStroke(new BasicStroke(1, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x - 1.5, 23, x - 1.5, 24.5));
        g.draw(new Line2D.Double(x + 1.5, 23, x + 1.5, 24.5));
    }

    private static void oval(Graphics2D g, Color color, double x, double y, double w, double h) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x - w / 2, y - h / 2, w, h));
    }

    @Override
    public int getIconWidth() { return 46; }

    @Override
    public int getIconHeight() { return 30; }
}
