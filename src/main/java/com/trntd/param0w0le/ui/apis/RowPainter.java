package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.kit.InputWord;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.util.Text;

import javax.swing.JList;
import javax.swing.ListCellRenderer;
import java.awt.AlphaComposite;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

/** Chon cach ve cho tung loai dong, va tra loi con tro dang o dau trong dong do. */
final class RowPainter extends PaintedRow implements ListCellRenderer<ApiLine> {

    private final ApiGrid grid;
    private final TableView v;
    private final ApiCell cell;
    private final GroupCell head;
    private ApiLine line;
    private boolean open;
    private int index;

    RowPainter(ApiGrid grid, ScanEngine engine) {
        this.grid = grid;
        this.v = grid.view;
        this.cell = new ApiCell(v);
        this.head = new GroupCell(v, engine, cell);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends ApiLine> list, ApiLine l, int i, boolean selected, boolean focus) {
        line = l;
        open = selected;
        index = i;
        getAccessibleContext().setAccessibleName(switch (l) {
            case ApiLine.Head h -> (h.group() == null ? "Not in a group" : "Group " + h.group().name()) + ", " + Text.plural(h.apis().size(), "API");
            case ApiLine.One o -> o.api().label() + (v.ticked.has(o.api()) ? ", ticked, " : ", ") + ScanWords.full(o.api(), v.found, v.paused);
            case ApiLine.Drop d -> "Take out of the group";
        });
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(100, switch (line) {
            case ApiLine.Head h -> head.height(h);
            case ApiLine.One o -> cell.height(o.api());
            case ApiLine.Drop d -> 68;
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = RowPaint.start(g);
        Palette p = Palette.now();
        boolean faded = line instanceof ApiLine.One o && grid.dragging().contains(o.api())
                || line instanceof ApiLine.Head h && h.group() != null && h.group() == grid.draggingGroup();
        if (faded) {
            g2.setColor(p.bg());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        }
        switch (line) {
            case ApiLine.Head h -> head.paint(g2, h, index, getWidth());
            case ApiLine.One o -> cell.paint(g2, o, index, open, rule(o), getWidth(), getHeight());
            case ApiLine.Drop d -> {
                g2.setColor(p.bg());
                g2.fillRect(0, 0, getWidth(), getHeight());
                RowPaint.text(g2, "Drop here to take it out of the group", Look.font(), p.soft(), v.cols.x(Col.ORDER) + GroupCell.NAME_IN, 48, getWidth());
            }
        }
        g2.dispose();
    }

    /** Ke manh sat nen co mau thi cat ngang goc bo, nen canh dong co mau thi khong ke. */
    private boolean rule(ApiLine.One o) {
        if (o.last() || RowPaint.coloured(o.api().tag(), open)) return false;
        int next = index + 1;
        return next >= grid.lines().size() || !(grid.lines().get(next) instanceof ApiLine.One n) || !RowPaint.coloured(n.api().tag(), grid.isSelectedIndex(next));
    }

    Spot spot(int row, Point p) {
        if (row < 0) return Spot.NONE;
        Rectangle r = grid.getCellBounds(row, row);
        int x = p.x - r.x;
        int y = p.y - r.y;
        return switch (grid.lines().get(row)) {
            case ApiLine.Head h -> Spot.of(row, head.what(h, x, y));
            case ApiLine.One o -> {
                int[] find = {0};
                Spot.What w = cell.what(o, x, y, find);
                yield new Spot(row, w, Math.max(0, find[0]));
            }
            case ApiLine.Drop d -> Spot.of(row, Spot.What.ROW);
        };
    }

    Rectangle name(int row) {
        if (row < 0 || !(grid.lines().get(row) instanceof ApiLine.Head h)) return null;
        Rectangle r = head.name(h);
        Rectangle c = grid.getCellBounds(row, row);
        r.translate(c.x, c.y);
        return r;
    }

    /** Chu nhac khi dung chuot. Chu <html> tu may chu khong duoc hieu la HTML, nen luon co chu khac dung truoc. */
    String tip(ApiLine line, Spot s, int x) {
        if (line instanceof ApiLine.Head h) return switch (s.what()) {
            case TICK -> h.group() == null ? "Tick every API that isn't in a group" : "Tick every API in " + h.group().name();
            case GRIP -> "Drag to move the group";
            case SETUP -> "Set up scans for every API in this group";
            case MENU -> "More for this group";
            case GO -> v.runs.tip(h.group());
            case STOP, OFF -> v.runs.stopTip(h.group());
            default -> h.group() == null ? null : "Drag to move the group. Double-click to rename it";
        };
        if (!(line instanceof ApiLine.One o)) return null;
        ApiEntry a = o.api();
        return switch (s.what()) {
            case TICK -> "Tick to work on several APIs together. The order you tick is the order they run in";
            case GRIP -> o.group() == null ? "Drag onto another API to put both in a group, or into a group you already have"
                    : "Drag to change the order, or into another group";
            case UP -> "Run earlier";
            case DOWN -> "Run later";
            case SETUP -> "Set up scans";
            case GO -> v.runs.tip(a);
            case STOP, OFF -> v.runs.stopTip(a);
            case FIND -> {
                Finding f = v.lines(a).get(s.n()).find();
                yield (f.falsePositive() ? "False positive, not counted. " : "") + f.severity().label + ". " + InputWord.full(f) + ". " + f.name() + ": " + f.title();
            }
            case FOLD -> {
                FoundLine l = v.lines(a).get(s.n());
                if (l.kind() == FoundLine.Kind.MORE) yield l.open() ? "Show only the first ones" : "Click to see all of them here";
                yield "Marked as false positive, so they aren't counted. Click to " + (l.open() ? "hide them" : "see them");
            }
            case RESTORE -> "It is a real find. Count it again";
            default -> v.cols.at(x) == Col.SCANS ? "Scans: " + ScanWords.full(a, v.found, v.paused)
                    : a.req().method() + " " + a.req().url() + (a.tag().note().isEmpty() ? "" : "   Note: " + a.tag().note());
        };
    }
}
