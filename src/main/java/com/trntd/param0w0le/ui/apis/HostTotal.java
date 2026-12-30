package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Ring;
import com.trntd.param0w0le.util.Text;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Vong tron tien do cua ca host, va con lai nhung scan nao. Mau nao la gi thi cham o hang bo loc ngay ben duoi da noi. */
final class HostTotal extends PaintedRow {

    private static final int RING = 56;
    private static final int THICK = 7;

    private Tally tally = new Tally(Map.of(), 0, 0);

    void show(List<ApiEntry> apis, boolean paused) {
        Tally next = Tally.of(apis, paused);
        if (next.equals(tally)) return;
        tally = next;
        getAccessibleContext().setAccessibleName(done() + rest() + ": " + tally.words());
        repaint();
    }

    private String done() { return tally.count(Tally.Part.DONE) + " of " + Text.plural(tally.all(), "scan") + " done"; }

    private String rest() { return tally.none() == 0 ? "" : ", " + Text.plural(tally.none(), "API") + " with no scans chosen"; }

    private String left() {
        if (tally.all() == 0) return "Choose scans for an API, then press Start";
        String left = tally.parts().entrySet().stream().filter(e -> e.getKey() != Tally.Part.DONE).map(e -> e.getValue() + " " + e.getKey().word).collect(Collectors.joining(", "));
        return left.isEmpty() ? "Nothing left to run" : left;
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(520, Math.max(RING, 2 * getFontMetrics(Look.font()).getHeight() + 10)); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        int top = (getHeight() - RING) / 2;
        Ring.paint(g2, 0, top, RING, THICK, tally.ring(), Tally.Part.IDLE.color());
        if (tally.all() > 0) {
            String t = tally.percent() + "%";
            Font f = Look.bold(1);
            FontMetrics m = g2.getFontMetrics(f);
            RowPaint.text(g2, t, f, p.ink(), (RING - m.stringWidth(t)) / 2, top + (RING - m.getHeight()) / 2 + m.getAscent(), RING);
        }
        int x = RING + 14;
        FontMetrics m = g2.getFontMetrics(Look.font(1));
        int y = getHeight() / 2 - 3 - m.getDescent();
        String main = tally.all() == 0 ? "Not started" : done();
        RowPaint.text(g2, main, Look.bold(1), p.ink(), x, y, getWidth() - x);
        int used = x + RowPaint.width(g2, main, Look.bold(1));
        if (tally.all() > 0) RowPaint.text(g2, rest(), Look.font(1), p.soft(), used, y, getWidth() - used);
        RowPaint.text(g2, left(), Look.font(), p.soft(), x, getHeight() / 2 + 3 + g2.getFontMetrics(Look.font()).getAscent(), getWidth() - x);
        g2.dispose();
    }
}
