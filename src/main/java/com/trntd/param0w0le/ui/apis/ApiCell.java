package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MarkColors;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Spans;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.TickBox;
import com.trntd.param0w0le.ui.kit.Tone;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

/** Ve mot dong API va biet con tro dang o phan nao cua dong. */
final class ApiCell {

    private static final int LINES = 4;
    private static final int PAD = 9;
    /** Khi co nhom, nen va duong ke cua API thut vao toi day, ben trai la duong noi voi ten nhom. */
    static final int INDENT = 78;
    /** So thu tu cua API, tinh tu dau cot Order. */
    private static final int NUMBER_IN = 42;

    private final TableView v;

    ApiCell(TableView v) { this.v = v; }

    private List<PathLines.Part> path(ApiEntry a) { return PathLines.of(a.req().target(), v.bold(), v.cols.room(Col.PATH), LINES); }

    int height(ApiEntry a) {
        FontMetrics m = v.plain();
        int rows = path(a).size() + (a.tag().note().isEmpty() ? 0 : 1);
        if (ScanBar.of(a) != null) rows = Math.max(rows, 2);
        return Math.max(rows * m.getHeight() + 2 * PAD, FoundCell.height(v.lines(a).size(), m));
    }

    /** Hai mui ten doi thu tu, chi co khi bang dang xep theo thu tu chay. */
    private Rectangle arrow(boolean up) {
        FontMetrics m = v.plain();
        int x = v.cols.x(Col.ORDER) + NUMBER_IN + 20;
        int mid = PAD + m.getHeight() / 2;
        return new Rectangle(x, up ? mid - 12 : mid, 18, 12);
    }

    /** Giua dong chu dau, cac nut ben phai canh theo day. */
    private int mid() { return PAD + v.plain().getHeight() / 2; }

    Spot.What what(ApiLine.One o, int x, int y, int[] find) {
        if (x < ApiCols.GRIP_END) return Spot.What.GRIP;
        if (x < v.cols.end(Col.TICK)) return Spot.What.TICK;
        if (o.number() > 0 && v.byOrder && arrow(true).contains(x, y) && o.number() > 1) return Spot.What.UP;
        if (o.number() > 0 && v.byOrder && arrow(false).contains(x, y) && o.number() < o.of()) return Spot.What.DOWN;
        // tu nut nay ra toi mep phai deu la no, khong can trung hinh
        if (x >= v.cols.setupAt()) return Spot.What.SETUP;
        Spot.What run = RowButtons.run(v.cols, mid(), x, y, v.runs.canStop(o.api()));
        if (run != Spot.What.ROW) return run;
        List<FoundLine> lines = v.lines(o.api());
        find[0] = FoundCell.hit(v.cols, lines.size(), x, y, v.plain());
        if (find[0] < 0) return Spot.What.ROW;
        return switch (lines.get(find[0]).kind()) {
            case MORE, FOLD -> Spot.What.FOLD;
            case WRONG -> FoundCell.restoreAt(v.cols, find[0], v.plain()).contains(x, y) ? Spot.What.RESTORE : Spot.What.FIND;
            default -> Spot.What.FIND;
        };
    }

    /** rule: co ke manh duoi dong khong. */
    void paint(Graphics2D g, ApiLine.One o, int row, boolean open, boolean rule, int w, int h) {
        Palette p = Palette.now();
        ApiEntry a = o.api();
        ApiCols c = v.cols;
        int from = c.groups() ? INDENT : 0;
        RowPaint.back(g, a.tag(), open, from, w, h);
        if (rule) {
            g.setColor(GroupCell.rule());
            g.fillRect(from, h - 1, w, 1);
        }
        if (o.group() != null) GroupLine.branch(g, c.x(Col.ORDER), mid(), from, h, o.last());
        // tren nen da to mau thi chu mau kho doc
        boolean marked = a.tag().mark() != Mark.NONE;
        Color soft = marked ? p.ink() : p.soft();
        FontMetrics m = v.plain();
        int y = PAD + m.getAscent();
        Marks.grip(g, PAD + m.getHeight() / 2, marked && from == 0 ? p.ink() : Marks.gripColor(v.over.row() == row, v.over.is(row, Spot.What.GRIP)));
        TickBox.paint(g, ApiCols.TICK_AT, PAD + (m.getHeight() - TickBox.SIZE) / 2, v.ticked.has(a) ? TickBox.State.ON : TickBox.State.OFF, "", true);
        boolean live = a.running() != null;
        if (o.number() > 0) RowPaint.text(g, String.valueOf(o.number()), live ? Look.bold(0) : Look.font(), live && !marked ? Tone.BLUE.strong() : soft, c.x(Col.ORDER) + NUMBER_IN, y, 30);
        if (o.number() > 0 && v.byOrder && (v.over.row() == row || open)) arrows(g, o, row, soft);
        RowPaint.text(g, a.req().method(), Look.font(-1), soft, c.x(Col.METHOD), y, c.room(Col.METHOD) + 8);
        path(g, a, y, soft);
        List<Span> scans = ScanWords.summary(a, v.paused, v.after(a));
        if (marked) scans = scans.stream().map(s -> new Span(s.text(), p.ink(), s.bold())).toList();
        Tally.Part stage = Tally.stage(a, v.paused);
        new Dot(stage).paint(g, c.x(Col.SCANS), PAD + (m.getHeight() - Dot.SIZE) / 2 + 1);
        Spans.paint(g, scans, "", Look.font(), c.x(Col.SCANS) + Dot.ROOM, y, c.room(Col.SCANS) - Dot.ROOM);
        ScanJob bar = ScanBar.of(a);
        if (bar != null) ScanBar.paint(g, bar, stage.color(), soft, c.x(Col.SCANS) + Dot.ROOM, y + m.getHeight(), c.room(Col.SCANS) - Dot.ROOM);
        Color under = MarkColors.row(a.tag().mark(), open, p.bg(), p.wash());
        FoundCell.paint(g, c, v.lines(a), m, marked, under, open, v.open, v.over, row);
        number(g, Col.SENT, a.requests() == 0 ? "" : String.format("%,d", a.requests()), soft, y, false);
        number(g, Col.STATUS, a.resp().ok() ? String.valueOf(a.resp().status()) : "", soft, y, false);
        number(g, Col.LENGTH, a.resp().ok() ? String.format("%,d", ApiSort.length(a)) : "", soft, y, false);
        RowButtons.run(g, c, mid(), under, v.over, row, Go.of(a), v.runs.canStop(a));
        RowButtons.setup(g, c, mid(), under, v.over, row);
    }

    private void arrows(Graphics2D g, ApiLine.One o, int row, Color soft) {
        Palette p = Palette.now();
        boolean up = v.over.is(row, Spot.What.UP);
        boolean down = v.over.is(row, Spot.What.DOWN);
        if (up) Marks.glow(g, arrow(true));
        if (down) Marks.glow(g, arrow(false));
        Marks.triangle(g, arrow(true), true, o.number() == 1 ? p.track() : up ? Tone.ROSE.strong() : soft);
        Marks.triangle(g, arrow(false), false, o.number() == o.of() ? p.track() : down ? Tone.ROSE.strong() : soft);
    }

    private void path(Graphics2D g, ApiEntry a, int y, Color soft) {
        ApiCols c = v.cols;
        int at = y;
        for (PathLines.Part part : path(a)) {
            RowPaint.text(g, part.path(), Look.bold(0), Palette.now().ink(), c.x(Col.PATH), at, c.room(Col.PATH) + 4);
            int used = v.bold().stringWidth(part.path());
            RowPaint.text(g, part.query(), Look.font(), soft, c.x(Col.PATH) + used, at, c.room(Col.PATH) - used + 8);
            at += v.plain().getHeight();
        }
        if (!a.tag().note().isEmpty()) RowPaint.text(g, "Note: " + a.tag().note().replace('\n', ' '), Look.font(), soft, c.x(Col.PATH), at, c.room(Col.PATH));
    }

    /** So canh phai trong cot, cot dang an thi thoi. */
    void number(Graphics2D g, Col col, String t, Color color, int y, boolean bold) {
        if (!v.cols.has(col) || t.isEmpty()) return;
        int w = RowPaint.width(g, t, bold ? Look.bold(0) : Look.font());
        RowPaint.text(g, t, bold ? Look.bold(0) : Look.font(), color, v.cols.end(col) - ApiCols.GAP - w, y, w + 2);
    }
}
