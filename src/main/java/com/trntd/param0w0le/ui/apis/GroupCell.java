package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Ring;
import com.trntd.param0w0le.ui.kit.Spans;
import com.trntd.param0w0le.ui.kit.TickBox;
import com.trntd.param0w0le.util.Text;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.Map;

/** Ve dong ten nhom: khong to nen, ten to va dam, moi cot la tong cua cac API ben duoi. Duong noi toi cac API nam o GroupLine. */
final class GroupCell {

    /** Khoang giua con bo va so. */
    private static final int BESIDE = 4;

    /** Khoang trong phia tren dong ten nhom, tru nhom dau tien. */
    private static final int APART = 10;
    /** Ten nhom bat dau tu day trong cot Order, truoc no la mui ten gap mo. */
    static final int NAME_IN = 18;
    private static final int RING = 32;

    private final TableView v;
    private final ScanEngine engine;
    private final ApiCell cell;

    GroupCell(TableView v, ScanEngine engine, ApiCell cell) {
        this.v = v;
        this.engine = engine;
        this.cell = cell;
    }

    static Color rule() { return new Color(Palette.now().isDark() ? 0x45424f : 0xdedbe6); }

    /** Phan "Not in a group" khong phai la nhom nen ten nho va nhat hon. */
    private static Font nameFont(ApiLine.Head h) { return Look.bold(h.group() == null ? 0 : 4); }

    private int tall(ApiLine.Head h) { return h.group() == null ? v.plain().getHeight() + 20 : Math.max(48, 2 * v.plain().getHeight() + 12); }

    static int gap(ApiLine.Head h) { return h.first() ? 0 : APART; }

    int height(ApiLine.Head h) { return tall(h) + gap(h); }

    private int mid(ApiLine.Head h) { return gap(h) + tall(h) / 2; }

    Spot.What what(ApiLine.Head h, int x, int y) {
        if (y < gap(h)) return Spot.What.ROW;
        if (x < ApiCols.GRIP_END && h.group() != null) return Spot.What.GRIP;
        if (h.group() != null && RowButtons.at(v.cols, Spot.What.MENU, mid(h)).contains(x, y)) return Spot.What.MENU;
        if (h.apis().isEmpty()) return Spot.What.ROW;
        if (x < v.cols.end(Col.TICK)) return Spot.What.TICK;
        if (h.group() == null) return Spot.What.ROW;
        return x >= v.cols.setupAt() ? Spot.What.SETUP : RowButtons.run(v.cols, mid(h), x, y, v.runs.canStop(h.group()));
    }

    /** Cho dat o sua ten nhom, tinh tu goc cua dong. */
    Rectangle name(ApiLine.Head h) {
        int x = v.cols.x(Col.ORDER) + NAME_IN - 6;
        return new Rectangle(x, gap(h) + (tall(h) - 30) / 2, Math.min(320, v.cols.x(Col.SCANS) - x - 12), 30);
    }

    /** Moi muc mot con bo va so cua rieng no. Mot con bo dung canh tong so thi bi doc nham la tat ca cung muc do. */
    private void levels(Graphics2D g, Map<Severity, Integer> n, int top, int y) {
        int need = n.values().stream().mapToInt(i -> Bug.WIDTH + BESIDE + RowPaint.width(g, String.valueOf(i), Look.font())).sum();
        // cot hep thi cac con bo dung sat nhau hon
        int gap = n.size() < 2 ? 0 : Math.clamp((v.cols.room(Col.FOUND) - need) / (n.size() - 1), 3, 14);
        int x = v.cols.x(Col.FOUND);
        for (Map.Entry<Severity, Integer> e : n.entrySet()) {
            String many = String.valueOf(e.getValue());
            int wide = RowPaint.width(g, many, Look.font());
            new Bug(e.getKey()).paint(g, x, top);
            RowPaint.text(g, many, Look.font(), Palette.now().ink(), x + Bug.WIDTH + BESIDE, y, wide);
            x += Bug.WIDTH + BESIDE + wide + gap;
        }
    }

    void paint(Graphics2D g, ApiLine.Head h, int row, int w) {
        Palette p = Palette.now();
        ApiCols c = v.cols;
        g.setColor(p.bg());
        g.fillRect(0, 0, w, height(h));
        int top = gap(h);
        int tall = tall(h);
        boolean over = v.over.row() == row;
        if (!h.first()) {
            g.setColor(rule());
            g.fillRect(0, top, w, 1);
        }
        FontMetrics m = v.plain();
        int y = top + (tall - m.getHeight()) / 2 + m.getAscent();
        long on = h.apis().stream().filter(v.ticked::has).count();
        if (h.group() != null) Marks.grip(g, top + tall / 2, Marks.gripColor(over, v.over.is(row, Spot.What.GRIP)));
        boolean empty = h.apis().isEmpty();
        if (!empty) TickBox.paint(g, ApiCols.TICK_AT, top + (tall - TickBox.SIZE) / 2, on == 0 ? TickBox.State.OFF : on == h.apis().size() ? TickBox.State.ON : TickBox.State.SOME, "", true);
        if (!empty) Marks.chevron(g, c.x(Col.ORDER), top + tall / 2 - 5, !h.folded(), over ? p.ink() : p.soft());
        if (!empty && !h.folded() && h.group() != null) GroupLine.start(g, c.x(Col.ORDER), top + tall / 2 + 9, top + tall);
        List<ApiEntry> all = h.group() == null ? h.apis() : engine.groups().members(h.group());
        name(g, h, all.size(), top, tall, y);
        levels(g, v.found.levels(all), top + (tall - Bug.HEIGHT) / 2, y);
        long sent = all.stream().mapToLong(ApiEntry::requests).sum();
        cell.number(g, Col.SENT, sent == 0 ? "" : String.format("%,d", sent), p.ink(), y, true);
        if (h.group() == null) return;
        progress(g, h.group(), all, top, tall);
        RowButtons.menu(g, c, mid(h), p.bg(), v.over, row);
        if (empty) return;
        RowButtons.run(g, c, mid(h), p.bg(), v.over, row, GroupState.of(engine, h.group()).go(), v.runs.canStop(h.group()));
        RowButtons.setup(g, c, mid(h), p.bg(), v.over, row);
    }

    private void name(Graphics2D g, ApiLine.Head h, int n, int top, int tall, int y) {
        Palette p = Palette.now();
        ApiGroup group = h.group();
        int x = v.cols.x(Col.ORDER) + NAME_IN;
        int end = v.cols.x(Col.SCANS) - 10;
        String more = n == 0 ? "No APIs yet" : Text.plural(n, "API") + (group == null ? "" : group.mode() == ApiGroup.Mode.ONE ? ", one by one" : ", all at once");
        int soft = v.plain().stringWidth(more) + 4;
        FontMetrics big = g.getFontMetrics(nameFont(h));
        String text = group == null ? "Not in a group" : group.name();
        int room = Math.max(60, end - x - soft - 12);
        RowPaint.text(g, text, nameFont(h), group == null ? p.soft() : p.ink(), x, top + (tall - big.getHeight()) / 2 + big.getAscent(), room);
        int used = Math.min(room, big.stringWidth(text));
        RowPaint.text(g, more, Look.font(), p.soft(), x + used + 12, y, end - x - used - 8);
    }

    private void progress(Graphics2D g, ApiGroup group, List<ApiEntry> all, int top, int tall) {
        Palette p = Palette.now();
        int x = v.cols.x(Col.SCANS);
        if (all.isEmpty()) {
            int first = top + tall / 2 - 1 - v.plain().getDescent();
            RowPaint.text(g, "Drag APIs here, or right-click a request", Look.font(), p.soft(), x, first, v.cols.room(Col.SCANS));
            RowPaint.text(g, "in Burp and pick Add to group", Look.font(), p.soft(), x, first + v.plain().getHeight() - 1, v.cols.room(Col.SCANS));
            return;
        }
        Tally t = Tally.of(all, v.paused);
        Ring.paint(g, x, top + (tall - RING) / 2, RING, 5, t.ring(), Tally.Part.IDLE.color());
        x += RING + 11;
        int room = v.cols.end(Col.SCANS) - x - 6;
        FontMetrics m = v.plain();
        int y = top + tall / 2 - 1 - m.getDescent();
        Spans.paint(g, GroupState.of(group, all, v.paused).say(), "", Look.font(), x, y, room);
        RowPaint.text(g, t.all() == 0 ? "Choose scans first" : t.words(), Look.font(-1), p.soft(), x, y + m.getHeight() - 1, room);
    }
}
