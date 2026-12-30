package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.TickBox;

import javax.swing.SwingUtilities;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/** Dau bang: bam ten cot de sap xep, keo mep phai de doi be rong, va o tick het cac API dang hien. */
final class ApiGridHead extends PaintedRow {

    private static final int EDGE = 5;
    private static final int LEAST = 60;

    private final ApiGrid grid;
    private final TableMemory memory;
    private final Runnable onChange;
    /** Cot dang duoc keo mep, null neu khong keo. */
    private Col pulling;
    private int from;
    private int was;

    ApiGridHead(ApiGrid grid, TableMemory memory, Runnable onChange) {
        this.grid = grid;
        this.memory = memory;
        this.onChange = onChange;
        getAccessibleContext().setAccessibleName("Tick every API shown, or sort by a column");
        setToolTipText("");
        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { if (SwingUtilities.isLeftMouseButton(e)) press(e); }

            @Override
            public void mouseDragged(MouseEvent e) { if (pulling != null) pull(e.getX()); }

            @Override
            public void mouseReleased(MouseEvent e) { pulling = null; }

            @Override
            public void mouseMoved(MouseEvent e) {
                Col c = cols().at(e.getX());
                setCursor(Cursor.getPredefinedCursor(edge(e.getX()) != null ? Cursor.E_RESIZE_CURSOR : c.named() || c == Col.TICK ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    private ApiCols cols() { return grid.view.cols; }

    /** Cot co mep phai nam ngay duoi con tro. */
    private Col edge(int x) {
        return cols().shown().stream().filter(c -> c.named() && c != Col.ORDER && Math.abs(cols().end(c) - x) <= EDGE).findFirst().orElse(null);
    }

    private void press(MouseEvent e) {
        Col edge = edge(e.getX());
        Col c = cols().at(e.getX());
        if (edge != null) {
            if (e.getClickCount() == 2) memory.widths.remove(edge);
            else pulling = edge;
            from = e.getX();
            was = cols().w()[edge.ordinal()];
            onChange.run();
        } else if (c == Col.TICK) {
            grid.group(grid.shown());
        } else if (c.named()) {
            memory.sortBy(c, cols().groups());
            onChange.run();
        }
    }

    private void pull(int x) {
        memory.widths.put(pulling, Math.max(LEAST, was + x - from));
        onChange.run();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (edge(e.getX()) != null) return "Drag to change the width. Double-click to fit it again";
        Col c = cols().at(e.getX());
        return c == Col.TICK ? "Tick every API shown (Ctrl+A)" : c == Col.ORDER ? "Show each group in the order it runs" : c.named() ? "Sort by " + c.title.toLowerCase() : null;
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(100, getFontMetrics(Look.font()).getHeight() + 9); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        g2.setColor(p.bg());
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(p.line());
        g2.fillRect(0, getHeight() - 1, getWidth(), 1);
        FontMetrics m = g2.getFontMetrics(Look.font());
        int y = 4 + m.getAscent();
        List<ApiEntry> all = grid.shown();
        long on = all.stream().filter(grid.view.ticked::has).count();
        TickBox.paint(g2, ApiCols.TICK_AT, 4 + (m.getHeight() - TickBox.SIZE) / 2, on == 0 ? TickBox.State.OFF : on == all.size() ? TickBox.State.ON : TickBox.State.SOME, "", !all.isEmpty());
        Col sort = memory.sort(cols().groups());
        for (Col c : cols().shown()) {
            if (c == Col.RUN) RowPaint.text(g2, c.title, Look.font(), p.soft(), cols().runAt(), y, 60);
            if (!c.named()) continue;
            boolean now = c == sort;
            String t = c.title + (now && c != Col.ORDER ? memory.down ? " ▼" : " ▲" : "");
            int w = RowPaint.width(g2, t, Look.font());
            int x = c.number ? cols().end(c) - ApiCols.GAP - w : c == Col.ORDER ? ApiCell.INDENT : cols().x(c);
            RowPaint.text(g2, t, Look.font(), now ? p.ink() : p.soft(), x, y, w + 2);
        }
        g2.dispose();
    }
}
