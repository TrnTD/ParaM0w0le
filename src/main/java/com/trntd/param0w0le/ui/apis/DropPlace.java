package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Cho se tha. group = null: ra khoi nhom. before: API dung ngay sau cho tha, null la cuoi nhom.
 * pair: API chua co nhom dang nam duoi con tro, tha vao thi ca hai thanh mot nhom moi.
 * line: vach nam o dau, -1 neu to sang ca dong row. order: keo ca nhom, beforeGroup la nhom dung ngay sau.
 */
record DropPlace(ApiGroup group, ApiEntry before, int number, int row, int line, boolean order, ApiGroup beforeGroup, ApiEntry pair) {

    /** Null neu tha o day khong doi gi. */
    static DropPlace at(ApiGrid grid, Groups groups, Point p, List<ApiEntry> which, ApiGroup moving) {
        int row = grid.rowAt(p);
        if (row < 0) return null;
        Rectangle r = grid.getCellBounds(row, row);
        boolean low = p.y > r.y + r.height / 2;
        ApiLine line = grid.lines().get(row);
        if (moving != null) return order(grid, line, p, moving);
        if (line instanceof ApiLine.Drop) return new DropPlace(null, null, 0, row, -1, false, null, null);
        ApiGroup g = line instanceof ApiLine.Head h ? h.group() : ((ApiLine.One) line).group();
        if (g == null) {
            boolean any = which.stream().anyMatch(a -> groups.of(a) != null);
            if (any) return new DropPlace(null, null, 0, grid.indexOf((ApiGroup) null), -1, false, null, null);
            if (!(line instanceof ApiLine.One o) || which.equals(List.of(o.api()))) return null;
            return new DropPlace(null, null, 0, row, -1, false, null, o.api());
        }
        List<ApiEntry> all = groups.members(g);
        boolean between = line instanceof ApiLine.One && grid.view.byOrder;
        int at = between ? all.indexOf(((ApiLine.One) line).api()) + (low ? 1 : 0)
                : line instanceof ApiLine.Head h && !h.folded() && grid.view.byOrder ? 0 : all.size();
        // tha canh chinh no thi tim API ke tiep khong bi keo
        ApiEntry before = all.stream().skip(at).filter(a -> !which.contains(a)).findFirst().orElse(null);
        int number = (int) all.stream().limit(at).filter(a -> !which.contains(a)).count() + 1;
        return new DropPlace(g, before, number, between ? row : grid.indexOf(g), between ? r.y + (low ? r.height : 0) : -1, false, null, null);
    }

    private static DropPlace order(ApiGrid grid, ApiLine line, Point p, ApiGroup moving) {
        List<ApiGroup> all = new ArrayList<>(grid.lines().stream().filter(l -> l instanceof ApiLine.Head h && h.group() != null).map(l -> ((ApiLine.Head) l).group()).toList());
        ApiGroup over = line instanceof ApiLine.Head h ? h.group() : line instanceof ApiLine.One o ? o.group() : null;
        int at = all.size();
        if (over != null) {
            int top = top(grid, over);
            int end = bottom(grid, over);
            at = all.indexOf(over) + (p.y > (top + end) / 2 ? 1 : 0);
        }
        int now = all.indexOf(moving);
        if (at == now || at == now + 1) return null;
        ApiGroup before = at < all.size() ? all.get(at) : null;
        int y = before != null ? top(grid, before) : bottom(grid, all.get(all.size() - 1));
        return new DropPlace(null, null, 0, -1, y, true, before, null);
    }

    private static int top(ApiGrid grid, ApiGroup g) {
        int i = grid.indexOf(g);
        return grid.getCellBounds(i, i).y + GroupCell.gap((ApiLine.Head) grid.lines().get(i));
    }

    private static int bottom(ApiGrid grid, ApiGroup g) {
        int i = grid.indexOf(g);
        while (i + 1 < grid.lines().size() && grid.lines().get(i + 1) instanceof ApiLine.One o && o.group() == g) i++;
        Rectangle r = grid.getCellBounds(i, i);
        return r.y + r.height;
    }

    void drop(GroupActions act, List<ApiEntry> which, ApiGroup moving) {
        if (order) act.move(moving, beforeGroup);
        else if (pair != null) act.create(together(which));
        else if (group == null) act.leave(which);
        else act.into(group, which, before);
    }

    /** API duoc tha len thi chay truoc, roi toi cac API vua keo. */
    private List<ApiEntry> together(List<ApiEntry> which) {
        if (which.contains(pair)) return which;
        List<ApiEntry> all = new ArrayList<>(List.of(pair));
        all.addAll(which);
        return all;
    }

    String say(String what, List<ApiEntry> which) {
        if (order) return "Move " + what;
        if (pair != null) return "New group: " + (which.contains(pair) ? what : Text.cut(pair.label(), 48) + " and " + what);
        if (group == null) return "Take " + what + " out of the group";
        return "Move " + what + " to " + group.name() + (which.size() == 1 ? ", number " + number : "");
    }

    void paint(Graphics2D g, ApiGrid grid) {
        if (line >= 0) {
            ApiDrag.line(g, line, grid.getWidth());
            return;
        }
        Rectangle r = grid.getCellBounds(row, row);
        int gap = switch (grid.lines().get(row)) {
            case ApiLine.Head h -> GroupCell.gap(h);
            case ApiLine.One o -> 0;
            case ApiLine.Drop d -> 18;
        };
        g.setColor(Tone.ROSE.strong());
        g.setStroke(new BasicStroke(2f));
        g.drawRect(r.x + 1, r.y + gap + 1, r.width - 3, r.height - gap - 3);
    }
}
