package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.InputWord;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.RoundBack;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

/** Ve o Found cua mot API: moi dong gom con bo muc do, ten, loai input, va tac dung neu du cho. Cai bao nham thi xam va co nut Restore. */
final class FoundCell {

    static final int PAD = 6;
    private static final int LINE = Bug.HEIGHT + 3;
    private static final String RESTORE = "Restore";
    private static final String WRONG = "False positive";

    private FoundCell() { }

    static Font nameFont() { return Look.code().deriveFont(Font.BOLD, Look.font().getSize2D() - 0.5f); }

    private static int line(FontMetrics m) { return Math.max(LINE, m.getHeight() + 4); }

    static int height(int lines, FontMetrics m) { return lines == 0 ? 0 : lines * line(m) + 2 * PAD; }

    /** Cho can cho chu "False positive" va nut Restore o cot tac dung. */
    static int wrongWidth(FontMetrics m) { return m.stringWidth(WRONG) + 12 + restoreWidth(m); }

    private static int restoreWidth(FontMetrics m) { return m.stringWidth(RESTORE) + 12; }

    /** Khung cua dong thu i, tinh tu goc cua dong API. */
    static Rectangle at(ApiCols c, int i, FontMetrics m) { return new Rectangle(c.x(Col.FOUND) - 6, PAD + i * line(m), c.room(Col.FOUND) + 8, line(m)); }

    static Rectangle restoreAt(ApiCols c, int i, FontMetrics m) {
        Rectangle r = at(c, i, m);
        int w = restoreWidth(m);
        return new Rectangle(r.x + r.width - w - 2, r.y + 2, w, r.height - 4);
    }

    /** Dong thu may dang bi chi vao, -1 neu khong co. */
    static int hit(ApiCols c, int lines, int x, int y, FontMetrics m) {
        for (int i = 0; i < lines; i++) if (at(c, i, m).contains(x, y)) return i;
        return -1;
    }

    /** Dong API dang chon co nen hong, nen ca cum ket qua nam chung tren mot nen trang de khong bi chim. */
    private static void sheet(Graphics2D g, ApiCols c, int lines, FontMetrics m) {
        Rectangle r = at(c, 0, m).union(at(c, lines - 1, m));
        r.grow(2, 2);
        Marks.glow(g, r, Palette.now().bg());
    }

    /** rowOpen: dong API nay dang chon. marked: dong API duoc to mau nen chu phai dam. under: mau nen cua dong API. open: ket qua dang mo o duoi. */
    static void paint(Graphics2D g, ApiCols c, List<FoundLine> lines, FontMetrics m, boolean marked, Color under, boolean rowOpen, Finding open, Spot over, int row) {
        Palette p = Palette.now();
        if (lines.isEmpty()) return;
        if (rowOpen) sheet(g, c, lines.size(), m);
        // cai dang mo co the nam trong mot dong gom dang dong lai
        boolean hidden = open != null && lines.stream().noneMatch(l -> l.find() == open);
        for (int i = 0; i < lines.size(); i++) {
            FoundLine l = lines.get(i);
            Rectangle r = at(c, i, m);
            boolean fold = l.folds();
            boolean more = l.kind() == FoundLine.Kind.MORE;
            boolean chosen = rowOpen && (fold ? hidden && more != open.falsePositive() : l.find() == open);
            boolean lit = over.n() == i && over.is(row, fold ? Spot.What.FOLD : Spot.What.FIND);
            if (chosen) RoundBack.paint(g, r.x, r.y, r.width, r.height, Tone.ROSE.tint(true), p.accent());
            else if (lit) Marks.glow(g, r, Tone.ROSE.tint(false));
            Color soft = chosen || marked ? p.ink() : p.soft();
            int x = r.x + 6;
            int y = r.y + (r.height - m.getHeight()) / 2 + m.getAscent();
            if (fold) Marks.chevron(g, x + (Bug.WIDTH - 10) / 2, r.y + (r.height - 10) / 2, l.open(), soft);
            if (fold) {
                String t = !more ? Text.plural(l.n(), "false positive") : l.open() ? "Show less" : l.n() + " more";
                RowPaint.text(g, t, Look.font(), soft, x + Bug.WIDTH + 7, y, r.x + r.width - x - Bug.WIDTH - 11);
                continue;
            }
            Color back = chosen ? Tone.ROSE.tint(true) : rowOpen ? p.bg() : under;
            find(g, c, l, i, m, y, soft, back, over.n() == i && over.is(row, Spot.What.RESTORE));
        }
    }

    private static void find(Graphics2D g, ApiCols c, FoundLine l, int i, FontMetrics m, int y, Color soft, Color under, boolean overRestore) {
        Finding f = l.find();
        boolean wrong = l.kind() == FoundLine.Kind.WRONG;
        Rectangle r = at(c, i, m);
        Rectangle button = restoreAt(c, i, m);
        int x = r.x + 6;
        int end = wrong ? button.x - 6 : r.x + r.width - 4;
        new Bug(f.severity(), wrong).paint(g, x, r.y + (r.height - Bug.HEIGHT) / 2);
        x += Bug.WIDTH + 7;
        int type = ColFit.type(m);
        // cot hep thi nut Restore quan trong hon loai input
        boolean typed = !wrong || end - x >= c.name() + type - 8;
        int name = Math.min(c.name(), Math.max(30, end - x - (typed ? type : 0)));
        RowPaint.text(g, f.name(), wrong ? nameFont().deriveFont(Font.PLAIN) : nameFont(), wrong ? soft : Palette.now().ink(), x, y, name - (typed ? 8 : 0));
        x += name;
        if (typed) RowPaint.text(g, InputWord.of(f), Look.font(), soft, x, y, Math.max(0, end - x));
        x += type + 4;
        if (typed && c.effect() && end - x > 40) RowPaint.text(g, wrong ? WRONG : f.title(), Look.font(), soft, x, y, end - x);
        if (!wrong) return;
        Marks.glow(g, button, overRestore ? Tone.ROSE.tint(false) : RowButtons.fill(under));
        Font small = Look.font(-1);
        int in = (button.width - RowPaint.width(g, RESTORE, small)) / 2;
        RowPaint.text(g, RESTORE, small, overRestore ? Tone.ROSE.strong() : Palette.now().ink(), button.x + in, y, button.width);
    }
}
