package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import javax.swing.Timer;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Keo API tha len API khac de tao nhom, doi thu tu, vao nhom khac, ra khoi nhom, hoac keo ca nhom de doi cho. Escape la huy. */
final class ApiDrag {

    /** Nhich it hon the nay thi van la mot cu bam. */
    private static final int START = 5;
    private static final int EDGE = 34;
    private static final int STEP = 12;

    private final ApiGrid grid;
    private final UiState state;
    private final GroupActions act;
    private final Timer scroll = new Timer(30, e -> scroll());
    private Point from;
    private Point at;
    private List<ApiEntry> apis = List.of();
    private ApiGroup group;
    private boolean on;
    private DropPlace to;

    ApiDrag(ApiGrid grid, UiState state, GroupActions act) {
        this.grid = grid;
        this.state = state;
        this.act = act;
    }

    boolean on() { return on; }

    Set<ApiEntry> apis() { return on && group == null ? new LinkedHashSet<>(apis) : Set.of(); }

    ApiGroup group() { return on ? group : null; }

    /** Vua nhan chuot vao mot dong API. */
    void arm(Point p, List<ApiEntry> which) {
        from = p;
        apis = List.copyOf(which);
        group = null;
    }

    void arm(Point p, ApiGroup g) {
        from = p;
        apis = List.of();
        group = g;
    }

    void to(Point p) {
        if (from == null) return;
        at = p;
        if (!on) {
            if (p.distance(from) < START) return;
            begin();
        }
        aim();
    }

    private void begin() {
        on = true;
        grid.view.over = Spot.NONE;
        grid.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        boolean inGroup = apis.stream().anyMatch(a -> state.engine.groups().of(a) != null);
        if (inGroup && grid.indexOf((ApiGroup) null) < 0) {
            List<ApiLine> more = new ArrayList<>(grid.lines());
            more.add(new ApiLine.Drop());
            grid.show(more);
        }
        scroll.start();
    }

    private void aim() {
        to = DropPlace.at(grid, state.engine.groups(), at, apis, group);
        grid.repaint();
    }

    /** Dua chuot toi sat mep thi bang tu cuon. */
    private void scroll() {
        Rectangle see = grid.getVisibleRect();
        int by = at.y < see.y + EDGE ? -STEP : at.y > see.y + see.height - EDGE ? STEP : 0;
        int y = Math.clamp(see.y + by, 0, Math.max(0, grid.getHeight() - see.height));
        if (by == 0 || y == see.y) return;
        at = new Point(at.x, at.y + y - see.y);
        see.y = y;
        grid.scrollRectToVisible(see);
        aim();
    }

    /** True neu vua keo that, du co tha vao cho nao hay khong. */
    boolean release() {
        boolean was = on;
        DropPlace place = to;
        List<ApiEntry> which = apis;
        ApiGroup g = group;
        end();
        if (!was) return false;
        if (place != null) place.drop(act, which, g);
        state.refresh();
        return true;
    }

    boolean cancel() {
        boolean was = on;
        end();
        if (was) state.refresh();
        return was;
    }

    private void end() {
        scroll.stop();
        if (on) grid.setCursor(Cursor.getDefaultCursor());
        on = false;
        from = null;
        to = null;
        apis = List.of();
        group = null;
    }

    private String name() { return group != null ? group.name() : apis.size() == 1 ? Text.cut(apis.get(0).label(), 48) : Text.plural(apis.size(), "API"); }

    void paint(Graphics g) {
        if (!on) return;
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        if (to != null) to.paint(g2, grid);
        String text = to == null ? name() : to.say(name(), apis);
        FontMetrics m = grid.getFontMetrics(Look.bold(0));
        Rectangle see = grid.getVisibleRect();
        int w = m.stringWidth(text) + 22;
        int h = m.getHeight() + 10;
        int x = Math.clamp(at.x + 14, see.x, Math.max(see.x, see.x + see.width - w - 8));
        int y = Math.clamp(at.y + 16, see.y, Math.max(see.y, see.y + see.height - h - 4));
        g2.setColor(to == null ? p.soft() : p.ink());
        g2.fillRoundRect(x, y, w, h, 10, 10);
        RowPaint.text(g2, text, Look.bold(0), p.bg(), x + 11, y + 5 + m.getAscent(), w);
        g2.dispose();
    }

    /** Vach hong cho biet se tha vao dau. */
    static void line(Graphics2D g, int y, int width) {
        g.setColor(Tone.ROSE.strong());
        g.fillRect(0, y - 1, width, 3);
    }
}
