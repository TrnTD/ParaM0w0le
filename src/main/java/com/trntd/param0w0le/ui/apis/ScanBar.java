package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** Thanh nho duoi ten scan: da thu bao nhieu ten tren bao nhieu. Chi co khi scan dang do, bi dung hoac bi loi. */
final class ScanBar {

    private static final int WIDTH = 110;
    private static final int LEAST = 30;
    private static final int THICK = 4;
    private static final int GAP = 9;
    /** De cot khong nhay khi so tang dan. */
    private static final String LONGEST = "10,000 of 10,000 names";

    private ScanBar() { }

    /** Scan can hien thanh, null neu khong co. Moi API chi mot, la scan dang chay neu co. */
    static ScanJob of(ApiEntry a) {
        ScanJob run = a.running();
        if (run != null) return shows(run) ? run : null;
        return a.jobs().stream().filter(j -> (j.state() == JobState.FAILED || j.state() == JobState.STOPPED) && shows(j)).findFirst().orElse(null);
    }

    /** Scan chi co mot buoc, hay thu lai dung mot ten, thi khong co gi de dem. */
    private static boolean shows(ScanJob j) { return !j.isCheck() && (j.total() > 1 || j.kind().guesses() && j.state() == JobState.RUNNING); }

    static String text(ScanJob j) {
        if (j.total() <= 0) return "getting ready";
        if (ScanWords.lastPart(j) && !j.state().over()) return String.format("finding timeouts, %,d left", j.lateCount());
        return String.format("%,d of %,d %s", Math.min(j.tested(), j.total()), j.total(), j.kind().guesses() ? "names" : "checks");
    }

    static int widest(FontMetrics m) { return WIDTH + GAP + m.stringWidth(LONGEST); }

    /** y: dong ke cua chu. Cot hep thi thanh ngan lai truoc, chu van doc duoc het. */
    static void paint(Graphics2D g, ScanJob j, Color color, Color soft, int x, int y, int room) {
        String text = text(j);
        int wide = Math.min(WIDTH, room - GAP - RowPaint.width(g, text, Look.font()));
        if (wide < LEAST) {
            RowPaint.text(g, text, Look.font(), soft, x, y, room);
            return;
        }
        int top = y - 6;
        g.setColor(Palette.now().track());
        g.fillRoundRect(x, top, wide, THICK, THICK, THICK);
        int done = j.total() <= 0 ? 0 : (int) (wide * Math.min(j.tested(), j.total()) / j.total());
        g.setColor(color);
        if (done > 0) g.fillRoundRect(x, top, Math.max(THICK, done), THICK, THICK, THICK);
        RowPaint.text(g, text, Look.font(), soft, x + wide + GAP, y, room - wide - GAP);
    }
}
