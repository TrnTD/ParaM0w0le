package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.util.Text;

import javax.swing.SwingUtilities;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Bam vao dau trong bang thi lam gi. Moi phan cua dong lam mot viec khac nhau. */
final class GridMouse {

    private final ApiGrid grid;
    private final UiState state;
    private final GroupActions act;
    private final Runnable setup;
    private final GroupMenu menu;
    private final Consumer<Finding> restore;
    private final ApiDrag drag;
    /** Dong bam gan nhat, dau kia cua mot lan Shift+bam. */
    private ApiEntry last;
    /** Viec de danh toi luc tha chuot, vi nguoi dung co the sap keo dong nay di. */
    private Runnable later;

    GridMouse(ApiGrid grid, UiState state, GroupActions act, Runnable setup, GroupMenu menu, Consumer<Finding> restore) {
        this.grid = grid;
        this.state = state;
        this.act = act;
        this.setup = setup;
        this.menu = menu;
        this.restore = restore;
        this.drag = new ApiDrag(grid, state, act);
    }

    void over(Spot s) {
        if (grid.view.over.equals(s) || drag.on()) return;
        grid.view.over = s;
        grid.setCursor(Cursor.getPredefinedCursor(s.what() == Spot.What.GRIP ? Cursor.MOVE_CURSOR : s.what().button() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        grid.repaint();
    }

    /** False neu da mo menu cua nhom, menu cua API khong duoc mo nua. */
    boolean right(MouseEvent e) {
        ApiLine line = grid.lineAt(e.getPoint());
        if (line instanceof ApiLine.One o) {
            // chuot phai vao dong ngoai cac dong da tick thi menu la cho rieng dong do
            if (e.getID() == MouseEvent.MOUSE_PRESSED && !state.ticked.has(o.api())) alone(o.api());
            return true;
        }
        if (line instanceof ApiLine.Head h && h.group() != null && e.isPopupTrigger()) menu.show(grid, e.getX(), e.getY(), h.group());
        return false;
    }

    void left(MouseEvent e) {
        switch (e.getID()) {
            case MouseEvent.MOUSE_PRESSED -> {
                grid.editor.close(true);
                grid.requestFocusInWindow();
                later = null;
                press(e);
            }
            case MouseEvent.MOUSE_RELEASED -> {
                boolean dropped = drag.release();
                Runnable todo = later;
                later = null;
                if (!dropped && todo != null) todo.run();
            }
            default -> { }
        }
    }

    void dragged(Point p) { drag.to(p); }

    boolean cancel() {
        later = null;
        return drag.cancel();
    }

    void paint(Graphics g) { drag.paint(g); }

    Set<ApiEntry> dragging() { return drag.apis(); }

    ApiGroup draggingGroup() { return drag.group(); }

    private void press(MouseEvent e) {
        ApiLine line = grid.lineAt(e.getPoint());
        Spot s = grid.spotAt(e.getPoint());
        if (line instanceof ApiLine.Head h) head(h, s, e);
        if (line instanceof ApiLine.One o) one(o, s, e);
    }

    private void head(ApiLine.Head h, Spot s, MouseEvent e) {
        ApiGroup g = h.group();
        switch (s.what()) {
            case TICK -> tick(h.apis());
            case GO -> {
                if (GroupState.of(state.engine, g).go() == Go.NONE) setup(g); else if (first(e)) act.go(g);
            }
            case STOP -> act.stop(g);
            case OFF -> { }
            case MENU -> {
                Point p = grid.getCellBounds(s.row(), s.row()).getLocation();
                menu.show(grid, e.getX() - 8, p.y + grid.getCellBounds(s.row(), s.row()).height, g);
            }
            case SETUP -> setup(g);
            default -> {
                if (g != null) drag.arm(e.getPoint(), g);
                if (s.what() == Spot.What.GRIP) return;
                boolean twice = e.getClickCount() == 2 && g != null;
                later = () -> {
                    // lan bam dau da thu gon nhom, lan hai mo lai roi sua ten
                    state.table.fold(h.key());
                    if (twice) state.table.folded.remove(h.key());
                    state.refresh();
                    if (twice) grid.editor.open(g);
                };
            }
        }
    }

    /** Mo Set up scans cho ca nhom. */
    private void setup(ApiGroup g) {
        state.ticked.clear();
        state.ticked.set(state.engine.groups().members(g), true);
        state.select(state.engine.groups().members(g).get(0));
        setup.run();
    }

    /** Quen tay bam dup thi chi tinh mot lan, khong thi vua Start xong da Pause. */
    private static boolean first(MouseEvent e) { return e.getClickCount() < 2; }

    private void one(ApiLine.One o, Spot s, MouseEvent e) {
        ApiEntry a = o.api();
        boolean choose = s.what() == Spot.What.GO && Go.of(a) == Go.NONE;
        if (s.what() == Spot.What.OFF) return;
        if (s.what() == Spot.What.GO && !choose) {
            if (first(e)) act.runs.go(a);
        } else if (s.what() == Spot.What.RESTORE) {
            if (first(e)) restore.accept(grid.view.lines(a).get(s.n()).find());
        } else if (s.what() == Spot.What.FOLD) {
            if (!first(e)) return;
            Set<Integer> open = grid.view.lines(a).get(s.n()).kind() == FoundLine.Kind.MORE ? state.table.allFinds : state.table.wrongOpen;
            boolean more = !open.remove(a.id()) && open.add(a.id());
            state.refresh();
            // dong o cuoi bang moc dai xuong duoi mep man hinh thi cuon len cho thay
            if (more) SwingUtilities.invokeLater(() -> grid.see(grid.indexOf(a)));
        } else if (s.what() == Spot.What.STOP) {
            act.runs.stop(a);
        } else if (s.what() == Spot.What.SETUP || choose) {
            // API nam trong cac dong da tick thi mo cua so cho tat ca
            if (!state.ticked.has(a)) alone(a);
            setup.run();
        } else if (s.what() == Spot.What.UP || s.what() == Spot.What.DOWN) {
            state.select(a);
            act.step(o.group(), a, s.what() == Spot.What.UP ? -1 : 1);
        } else if (e.isShiftDown()) {
            range(a);
        } else if (s.what() == Spot.What.TICK) {
            toggle(a);
        } else if (e.isControlDown() || e.isMetaDown()) {
            if (state.ticked.of(grid.shown()).isEmpty() && state.api() != null && state.api() != a) state.ticked.set(state.api(), true);
            toggle(a);
        } else {
            List<ApiEntry> on = state.ticked.inOrder(grid.shown());
            drag.arm(e.getPoint(), state.ticked.has(a) ? on : List.of(a));
            // dong da tick thi doi tha chuot moi bo tick, de con keo ca loat di duoc
            // nho ket qua ngay luc nhan, vi toi luc tha chuot o Found co the da doi dong
            Finding f = s.what() == Spot.What.FIND ? grid.view.lines(a).get(s.n()).find() : null;
            Runnable open = () -> {
                alone(a);
                // bam vao API la xem request goc de sua, bam vao ket qua moi mo ket qua
                if (f != null) state.select(f); else state.showOriginal();
            };
            if (state.ticked.has(a)) later = open; else open.run();
            if (e.getClickCount() == 2 && s.what() == Spot.What.ROW) setup.run();
        }
    }

    /** Mo mot API va bo het tick. Bam nham thi Undo tick lai. */
    private void alone(ApiEntry a) {
        clearTicks();
        last = a;
        state.select(a);
    }

    void clearTicks() {
        Set<Integer> was = state.ticked.save();
        state.ticked.clear();
        if (was.size() > 1) {
            state.undo.push("Untick " + Text.plural(was.size(), "API"), () -> {
                state.ticked.restore(was);
                state.refresh();
            });
        }
        if (!was.isEmpty()) state.refresh();
    }

    void toggle(ApiEntry a) {
        state.ticked.set(a, !state.ticked.has(a));
        last = a;
        state.refresh();
    }

    void tick(List<ApiEntry> which) {
        state.ticked.set(which, !which.stream().allMatch(state.ticked::has));
        state.refresh();
    }

    private void range(ApiEntry to) {
        List<ApiEntry> all = grid.shown();
        int i = Math.max(0, all.indexOf(last == null ? state.api() : last));
        int j = all.indexOf(to);
        state.ticked.clear();
        state.ticked.set(all.subList(Math.min(i, j), Math.max(i, j) + 1), true);
        state.refresh();
    }
}
