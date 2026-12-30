package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.Tag;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MarkColors;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.RoundBack;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.util.Map;

/** Cac net ve chung cho dong API va dong ket qua. */
public final class RowPaint {

    static final int NOTE = 11;
    /** Chua mep phai mot chut, nen cham mep thi khong thay goc bo. */
    private static final int RIGHT = 6;

    private RowPaint() { }

    public static Graphics2D start(Graphics g) {
        Graphics2D g2 = Look.smooth(g);
        if (Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints") instanceof Map<?, ?> hints) g2.addRenderingHints(hints);
        else g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    /** Chi dong dang mo moi doi nen. Dong duoc tick da co o tick, to nen nua thi khong biet ben duoi la cua dong nao. */
    static boolean coloured(Tag tag, boolean open) { return open || tag.mark() != Mark.NONE; }

    /** Nen co mau bat dau tu from, ben trai de trang. Dong dang chon co them vach o dau nen, nen van nhan ra khi nen co mau danh dau. */
    static void back(Graphics2D g, Tag tag, boolean open, int from, int w, int h) {
        Palette p = Palette.now();
        g.setColor(p.bg());
        g.fillRect(0, 0, w, h);
        if (!coloured(tag, open)) return;
        int left = Math.max(from, 2);
        RoundBack.paint(g, left, 0, w - left - RIGHT, h - 1, MarkColors.row(tag.mark(), open, p.bg(), p.wash()), open ? p.accent() : null);
    }

    /** To giay nho bao dong nay co ghi chu. */
    static void note(Graphics2D g, int x, int y) {
        Palette p = Palette.now();
        g.setColor(p.ink());
        g.drawRoundRect(x, y, NOTE - 1, NOTE - 1, 3, 3);
        for (int i = 3; i < 9; i += 3) g.drawLine(x + 3, y + i, x + NOTE - 4, y + i);
    }

    public static int width(Graphics2D g, String s, Font f) { return g.getFontMetrics(f).stringWidth(s); }

    /** Ve chu, dai qua thi cat bang dau ba cham. */
    public static void text(Graphics2D g, String s, Font f, Color c, int x, int y, int width) {
        g.setFont(f);
        g.setColor(c);
        FontMetrics m = g.getFontMetrics();
        String t = s;
        if (m.stringWidth(t) > width) {
            // chi can phan dau, duong dan co the dai hang nghin ky tu
            int n = Math.min(t.length(), 400);
            while (n > 0 && m.stringWidth(t.substring(0, n) + "…") > width) n--;
            t = t.substring(0, n) + "…";
        }
        g.drawString(t, x, y);
    }
}
