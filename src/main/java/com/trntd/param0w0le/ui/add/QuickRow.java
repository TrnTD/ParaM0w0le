package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.ui.apis.RowPaint;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Mot nhom trong o chon nhanh: ten ben trai, so API ben phai. */
final class QuickRow extends JPanel implements ListCellRenderer<QuickGroup.Row> {

    private QuickGroup.Row row;
    private boolean on;

    @Override
    public Component getListCellRendererComponent(JList<? extends QuickGroup.Row> list, QuickGroup.Row r, int i, boolean selected, boolean focus) {
        row = r;
        on = selected;
        getAccessibleContext().setAccessibleName(r.text() + (r.more().isEmpty() ? "" : ", " + r.more()));
        return this;
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(100, getFontMetrics(Look.font()).getHeight() + 14); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        g2.setColor(on ? p.wash() : p.bg());
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (on) {
            g2.setColor(p.accent());
            g2.fillRect(0, 0, 3, getHeight());
        }
        FontMetrics m = g2.getFontMetrics(Look.font());
        int y = 7 + m.getAscent();
        int more = m.stringWidth(row.more());
        RowPaint.text(g2, row.more(), Look.font(), p.soft(), getWidth() - 16 - more, y, more + 2);
        RowPaint.text(g2, row.text(), row.group() == null ? Look.font() : Look.bold(0), row.here() ? p.soft() : p.ink(), 16, y, getWidth() - 48 - more);
        g2.dispose();
    }
}
