package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Severity;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Con bo mang chu H, M, L hay I tren lung: muc do cua mot ket qua. faded: ket qua bi danh dau bao nham. */
public record Bug(Severity severity, boolean faded) implements Icon {

    public static final int WIDTH = 22;
    public static final int HEIGHT = 20;
    /** Rau va chan, moi dong la mot doan thang. */
    private static final double[][] LIMBS = {
            {5.5, 8, 2.3, 5.8}, {16.5, 8, 19.7, 5.8}, {4.5, 12, 1.2, 12}, {17.5, 12, 20.8, 12},
            {5.5, 15.5, 2.5, 18}, {16.5, 15.5, 19.5, 18}, {9, 3, 7.5, 1}, {13, 3, 14.5, 1}};

    public Bug(Severity severity) { this(severity, false); }

    public static Color color(Severity s) {
        boolean dark = Palette.now().isDark();
        return new Color(switch (s) {
            case HIGH -> dark ? 0xff8577 : 0xb81c1c;
            case MEDIUM -> dark ? 0xff9d4d : 0xe86a00;
            case LOW -> dark ? 0x5fd49a : 0x157347;
            case INFO -> dark ? 0x62c1f5 : 0x1488cc;
        });
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) { paint(g, x, y); }

    public void paint(Graphics g, int x, int y) {
        Graphics2D g2 = Look.text(Look.smooth(g));
        g2.translate(x, y);
        g2.setColor(faded ? Palette.now().off() : color(severity));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D legs = new Path2D.Double();
        for (double[] l : LIMBS) {
            legs.moveTo(l[0], l[1]);
            legs.lineTo(l[2], l[3]);
        }
        g2.draw(legs);
        g2.fill(new Arc2D.Double(7.3, 1.6, 7.4, 7.2, 0, 180, Arc2D.CHORD));
        g2.fill(new RoundRectangle2D.Double(4.5, 5, 13, 14.5, 12.4, 12.4));
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        FontMetrics m = g2.getFontMetrics();
        String t = severity.label.substring(0, 1);
        g2.setColor(Palette.now().isDark() ? new Color(0x211f27) : Color.WHITE);
        g2.drawString(t, 11 - m.stringWidth(t) / 2f, 15.8f);
        g2.dispose();
    }

    @Override
    public int getIconWidth() { return WIDTH; }

    @Override
    public int getIconHeight() { return HEIGHT; }
}
