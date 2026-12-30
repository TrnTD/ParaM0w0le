package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Duong noi tu ten nhom xuong tung API cua nhom. No thay cho mau nen: nhin duong la biet API thuoc nhom nao. */
final class GroupLine {

    /** Ngay duoi mui ten gap mo cua nhom, tinh tu dau cot Order. */
    static final int AT = 5;
    private static final int CURVE = 7;

    private GroupLine() { }

    /** Doan tu mui ten xuong het dong ten nhom. */
    static void start(Graphics2D g, int left, int from, int bottom) {
        Path2D p = new Path2D.Double();
        p.moveTo(left + AT, from);
        p.lineTo(left + AT, bottom);
        draw(g, p);
    }

    /** Re vao mot API. mid: giua dong chu dau. end: cho nen cua API bat dau. last: API cuoi thi duong dung lai o day. */
    static void branch(Graphics2D g, int left, int mid, int end, int height, boolean last) {
        int x = left + AT;
        Path2D p = new Path2D.Double();
        p.moveTo(x, 0);
        p.lineTo(x, mid - CURVE);
        p.quadTo(x, mid, x + CURVE, mid);
        p.lineTo(end - 5, mid);
        if (!last) {
            p.moveTo(x, mid - CURVE);
            p.lineTo(x, height);
        }
        draw(g, p);
    }

    private static void draw(Graphics2D g, Path2D p) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(Palette.now().off());
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.draw(p);
        g2.dispose();
    }
}
