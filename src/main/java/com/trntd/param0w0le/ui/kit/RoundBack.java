package com.trntd.param0w0le.ui.kit;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Nen cua dong dang chon hoac dong duoc to mau, goc bo nhe. Vach o dau dong nam trong nen nen cong theo goc, khong tho ra. */
public final class RoundBack {

    private static final int RADIUS = 4;
    private static final int BAR = 3;

    private RoundBack() { }

    /** bar: mau vach o dau dong, null neu khong co. */
    public static void paint(Graphics g, int x, int y, int w, int h, Color fill, Color bar) {
        Graphics2D g2 = Look.smooth(g);
        RoundRectangle2D all = new RoundRectangle2D.Double(x, y, w, h, 2 * RADIUS, 2 * RADIUS);
        g2.setColor(bar == null ? fill : bar);
        g2.fill(all);
        if (bar != null) {
            Area rest = new Area(all);
            rest.intersect(new Area(new Rectangle2D.Double(x + BAR, y, w - BAR, h)));
            g2.setColor(fill);
            g2.fill(rest);
        }
        g2.dispose();
    }
}
