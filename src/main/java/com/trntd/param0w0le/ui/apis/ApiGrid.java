package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.AbstractAction;
import javax.swing.AbstractListModel;
import javax.swing.JList;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Bang API: danh sach dong, dong dang mo, va cho dang cuon. Viec bam chuot nam o GridMouse, ve nam o RowPainter. */
final class ApiGrid extends JList<ApiLine> {

    private final UiState state;
    final TableView view;
    private final RowPainter painter;
    private final GridMouse mouse;
    final NameEditor editor;
    private final Rows rows;
    private boolean quiet;
    private long heights;

    /** setup: mo cua so Set up scans. menu: mo menu cua nhom. restore: bo danh dau bao nham. */
    ApiGrid(UiState state, GroupActions act, Runnable setup, GroupMenu menu, Consumer<Finding> restore) {
        super(new Rows());
        this.rows = (Rows) getModel();
        this.state = state;
        this.view = new TableView(this, state.engine.groups(), state.ticked, act.runs, state.table);
        this.painter = new RowPainter(this, state.engine);
        this.editor = new NameEditor(this, act);
        this.mouse = new GridMouse(this, state, act, setup, menu, restore);
        setCellRenderer(painter);
        setFixedCellWidth(100);
        setBackground(Palette.now().bg());
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        addListSelectionListener(e -> {
            if (quiet || e.getValueIsAdjusting()) return;
            if (getSelectedValue() instanceof ApiLine.One o) state.select(o.api()); else skipHead();
        });
        bind("SPACE", () -> { if (state.api() != null) mouse.toggle(state.api()); });
        bind("ESCAPE", () -> { if (!mouse.cancel()) clearTicks(); });
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    private void bind(String key, Runnable action) {
        getInputMap().put(KeyStroke.getKeyStroke(key), "grid " + key);
        getActionMap().put("grid " + key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    /** Mui ten di qua dong ten nhom thi nhay toi API ke tiep, khong dung lai o do. */
    private void skipHead() {
        int now = getSelectedIndex();
        int was = indexOf(state.api());
        if (now < 0) return;
        int step = now < was ? -1 : 1;
        int to = now;
        while (to >= 0 && to < rows.all.size() && !(rows.all.get(to) instanceof ApiLine.One)) to += step;
        if (to < 0 || to >= rows.all.size()) to = was;
        if (to < 0) return;
        setSelectedIndex(to);
        ensureIndexIsVisible(to);
    }

    List<ApiLine> lines() { return rows.all; }

    /** Cac API dang hien, dung thu tu tren man hinh, ke ca API trong nhom dang thu gon. */
    List<ApiEntry> shown() {
        List<ApiEntry> out = new ArrayList<>();
        for (ApiLine l : rows.all) {
            if (l instanceof ApiLine.One o) out.add(o.api());
            else if (l instanceof ApiLine.Head h && h.folded()) out.addAll(h.apis());
        }
        return out;
    }

    int indexOf(ApiEntry a) {
        for (int i = 0; i < rows.all.size(); i++) if (rows.all.get(i) instanceof ApiLine.One o && o.api() == a) return i;
        return -1;
    }

    /** Dong ten cua nhom nay, null la phan "Not in a group". */
    int indexOf(ApiGroup g) {
        for (int i = 0; i < rows.all.size(); i++) if (rows.all.get(i) instanceof ApiLine.Head h && h.group() == g) return i;
        return -1;
    }

    int rowAt(Point p) {
        int i = locationToIndex(p);
        return i >= 0 && getCellBounds(i, i).contains(p) ? i : -1;
    }

    ApiLine lineAt(Point p) { return rowAt(p) < 0 ? null : rows.all.get(rowAt(p)); }

    Spot spotAt(Point p) { return painter.spot(rowAt(p), p); }

    Rectangle nameBox(ApiGroup g) { return painter.name(indexOf(g)); }

    void clearTicks() { mouse.clearTicks(); }

    void group(List<ApiEntry> which) { mouse.tick(which); }

    void tickAll() {
        state.ticked.set(shown(), true);
        state.refresh();
    }

    /* ---- chuot ---- */

    @Override
    protected void processMouseEvent(MouseEvent e) {
        if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
            if (mouse.right(e)) super.processMouseEvent(e);
        } else if (SwingUtilities.isLeftMouseButton(e) && e.getID() != MouseEvent.MOUSE_ENTERED && e.getID() != MouseEvent.MOUSE_EXITED) {
            ToolTipManager.sharedInstance().mousePressed(e);
            mouse.left(e);
        } else {
            if (e.getID() == MouseEvent.MOUSE_EXITED) mouse.over(Spot.NONE);
            super.processMouseEvent(e);
        }
    }

    @Override
    protected void processMouseMotionEvent(MouseEvent e) {
        if (e.getID() == MouseEvent.MOUSE_DRAGGED) {
            mouse.dragged(e.getPoint());
            return;
        }
        mouse.over(spotAt(e.getPoint()));
        super.processMouseMotionEvent(e);
    }

    @Override
    public String getToolTipText(MouseEvent e) { return painter.tip(lineAt(e.getPoint()), spotAt(e.getPoint()), e.getX()); }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        mouse.paint(g);
    }

    /* ---- du lieu ---- */

    /** Doi noi dung ma dong dang nhin thay van o nguyen cho cu. */
    void show(List<ApiLine> next) {
        boolean same = next.equals(rows.all);
        long tall = shapes(next);
        if (!same || tall != heights) {
            int top = getFirstVisibleIndex();
            ApiLine anchor = top >= 0 && top < rows.all.size() ? rows.all.get(top) : null;
            int offset = anchor == null ? 0 : getVisibleRect().y - getCellBounds(top, top).y;
            heights = tall;
            quiet = true;
            rows.all = List.copyOf(next);
            rows.changed();
            quiet = false;
            // chieu cao dong duoc nho san, phai bat tinh lai
            setFixedCellHeight(10);
            setFixedCellHeight(-1);
            int now = anchor instanceof ApiLine.One o ? indexOf(o.api()) : anchor instanceof ApiLine.Head h ? indexOf(h.group()) : -1;
            if (now >= 0 && getParent() instanceof JViewport v) {
                int max = Math.max(0, getPreferredSize().height - v.getExtentSize().height);
                v.setViewPosition(new Point(0, Math.clamp(getCellBounds(now, now).y + offset, 0, max)));
            }
        }
        follow();
        editor.place();
        repaint();
    }

    /** Doi khi be rong, ghi chu, thanh tien do hoac so ket qua doi, vi luc do chieu cao cua dong co the khac. */
    private long shapes(List<ApiLine> lines) {
        long h = getWidth() * 31L + view.cols.w()[Col.PATH.ordinal()];
        for (ApiLine l : lines) h = h * 31 + (l instanceof ApiLine.One o ? (o.api().tag().note().isEmpty() ? 0 : 7) + (ScanBar.of(o.api()) == null ? 0 : 3) + 8 * view.lines(o.api()).size() + 31 * System.identityHashCode(o.api().req()) : 1);
        return h;
    }

    /** API dang mo vua doi thi cuon toi no, con khong thi de yen cho nguoi dung dang cuon. */
    private void follow() {
        int i = indexOf(state.api());
        if (i == getSelectedIndex()) return;
        quiet = true;
        if (i < 0) clearSelection(); else {
            setSelectedIndex(i);
            see(i);
        }
        quiet = false;
    }

    void see(int i) {
        Rectangle r = i < 0 ? null : getCellBounds(i, i);
        // API dau tien cua nhom thi cho thay ca ten nhom
        if (r != null && i > 0 && rows.all.get(i - 1) instanceof ApiLine.Head) r.add(getCellBounds(i - 1, i - 1));
        if (r != null) scrollRectToVisible(r);
    }

    Set<ApiEntry> dragging() { return mouse.dragging(); }

    ApiGroup draggingGroup() { return mouse.draggingGroup(); }

    private static final class Rows extends AbstractListModel<ApiLine> {

        private List<ApiLine> all = new ArrayList<>();

        @Override
        public int getSize() { return all == null ? 0 : all.size(); }

        @Override
        public ApiLine getElementAt(int i) { return all.get(i); }

        void changed() { fireContentsChanged(this, 0, Math.max(0, all.size() - 1)); }
    }
}
