package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.MarkColors;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.RunIcon;
import com.trntd.param0w0le.ui.kit.SetupIcon;
import com.trntd.param0w0le.ui.kit.Tone;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Cac nut ben phai moi dong: chay hoac tam dung, dung han, Set up scans. Dong nhom va dong API dung chung nen thang cot.
 * Nut nao cung co nen, khong co nen thi nguoi dung tuong la chu hay hinh trang tri.
 */
final class RowButtons {

    static final int WIDTH = 30;
    static final int HEIGHT = 26;
    private static final int GAP = 5;
    private static final int EDGE = 12;
    /** Be rong cot Run va cot Set up scans. Hai nhom nut cach nhau xa hon hai nut chay. */
    static final int RUN = 2 * WIDTH + GAP + 10;
    static final int SETUP = WIDTH + EDGE;
    /** Nut "..." cua nhom nam ngay truoc cot Run. */
    static final int MENU = WIDTH + GAP;

    private RowButtons() { }

    /** mid: giua nut theo chieu doc. */
    static Rectangle at(ApiCols c, Spot.What what, int mid) {
        int run = c.runAt();
        int x = switch (what) {
            case GO -> run;
            case STOP -> run + WIDTH + GAP;
            case MENU -> run - MENU;
            default -> c.setupAt();
        };
        return new Rectangle(x, mid - HEIGHT / 2, WIDTH, HEIGHT);
    }

    /** Nut chay nao nam o day, ROW neu khong co. Khe giua hai nut khong lam gi, de bam lech khong mo nham dong. */
    static Spot.What run(ApiCols c, int mid, int x, int y, boolean canStop) {
        Rectangle go = at(c, Spot.What.GO, mid);
        Rectangle stop = at(c, Spot.What.STOP, mid);
        if (go.contains(x, y)) return Spot.What.GO;
        if (stop.contains(x, y)) return canStop ? Spot.What.STOP : Spot.What.OFF;
        return y >= go.y && y < go.y + HEIGHT && x >= go.x && x < c.setupAt() ? Spot.What.OFF : Spot.What.ROW;
    }

    /** under: mau nen cua dong. Dong nen trang thi nut xam nhat, dong co mau thi nut phai sang hon nen. */
    static Color fill(Color under) {
        Palette p = Palette.now();
        if (under.equals(p.bg())) return Tone.PLAIN.tint(false);
        return p.isDark() ? MarkColors.blend(p.ink(), under, 0.16) : p.bg();
    }

    /** Ve nen nut, tra ve mau de ve hinh len tren. */
    private static Color back(Graphics2D g, Rectangle r, Color under, boolean lit, boolean usable, Tone hover) {
        Palette p = Palette.now();
        Color fill = fill(under);
        Marks.glow(g, r, !usable ? MarkColors.blend(fill, under, 0.45) : lit ? hover.tint(true) : fill);
        return !usable ? p.off() : lit ? hover.strong() : p.ink();
    }

    static void run(Graphics2D g, ApiCols c, int mid, Color under, Spot over, int row, Go go, boolean canStop) {
        Rectangle r = at(c, Spot.What.GO, mid);
        icon(g, r, go.icon, back(g, r, under, over.is(row, Spot.What.GO), true, Tone.ROSE));
        r = at(c, Spot.What.STOP, mid);
        icon(g, r, RunIcon.STOP, back(g, r, under, over.is(row, Spot.What.STOP), canStop, Tone.RED));
    }

    private static void icon(Graphics2D g, Rectangle r, RunIcon i, Color ink) { i.paint(g, r.x + (WIDTH - RunIcon.SIZE) / 2, r.y + (HEIGHT - RunIcon.SIZE) / 2, ink); }

    static void setup(Graphics2D g, ApiCols c, int mid, Color under, Spot over, int row) {
        Rectangle r = at(c, Spot.What.SETUP, mid);
        Color ink = back(g, r, under, over.is(row, Spot.What.SETUP), true, Tone.ROSE);
        SetupIcon.paint(g, r.x + (WIDTH - SetupIcon.SIZE) / 2, r.y + (HEIGHT - SetupIcon.SIZE) / 2, ink);
    }

    static void menu(Graphics2D g, ApiCols c, int mid, Color under, Spot over, int row) {
        Rectangle r = at(c, Spot.What.MENU, mid);
        Marks.dots(g, r, back(g, r, under, over.is(row, Spot.What.MENU), true, Tone.ROSE));
    }
}
