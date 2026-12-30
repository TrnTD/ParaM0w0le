package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.util.Text;

import javax.swing.AbstractAction;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** O chon nhom cho phim tat: go de loc, Enter de them vao dong dang chon, go ten chua co thi tao nhom moi. */
public final class QuickGroup extends JPanel {

    /** Mot dong. group = null: tao nhom moi ten name, rong thi tu dat ten. here: request da o san nhom nay. */
    record Row(ApiGroup group, String name, int size, boolean here) {

        String text() { return group != null ? group.name() : name.isEmpty() ? "New group" : "New group \"" + name + "\""; }

        String more() { return group == null ? "" : here ? "Already here" : size == 0 ? "No APIs yet" : Text.plural(size, "API"); }
    }

    private final List<ApiGroup> groups;
    private final ToIntFunction<ApiGroup> size;
    private final ApiGroup now;
    private final Consumer<Into> pick;
    private final Runnable done;
    private final DefaultListModel<Row> rows = new DefaultListModel<>();
    final JList<Row> list = new JList<>(rows);
    final SearchField search = new SearchField("Find a group, or type a new name", 26, this::fill);

    /** groups: nhom hay dung nhat dung truoc. now: nhom dang chua request nay, null neu chua o nhom nao. done: dong cua so. */
    public QuickGroup(String request, List<ApiGroup> groups, ToIntFunction<ApiGroup> size, ApiGroup now, Consumer<Into> pick, Runnable done) {
        super(new BorderLayout());
        this.groups = groups;
        this.size = size;
        this.now = now;
        this.pick = pick;
        this.done = done;
        Palette p = Palette.now();
        setBackground(p.panel());
        Stack top = new Stack();
        top.setBorder(Look.pad(12, 14, 10, 14));
        top.put(Look.soft(Text.cut(request, 62)), 0);
        top.put(search, 8);
        add(top, BorderLayout.NORTH);

        list.setCellRenderer(new QuickRow());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(p.bg());
        list.setFocusable(false);
        list.getAccessibleContext().setAccessibleName("Groups on this host");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { if (at(e) >= 0) list.setSelectedIndex(at(e)); }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || at(e) < 0) return;
                list.setSelectedIndex(at(e));
                go();
            }
        };
        list.addMouseListener(mouse);
        list.addMouseMotionListener(mouse);
        add(Look.scroll(list, p.bg()));

        JPanel foot = Look.panel(p.panel());
        foot.setBorder(Look.pad(8, 14, 10, 14));
        foot.add(Look.soft("Enter adds it. Then choose its scans in the APIs tab."));
        add(foot, BorderLayout.SOUTH);

        key("DOWN", () -> move(1));
        key("UP", () -> move(-1));
        key("ENTER", this::go);
        key("ESCAPE", done);
        fill();
    }

    /** make: dung noi dung, nhan viec dong cua so. */
    public static void open(Component near, Function<Runnable, QuickGroup> make) {
        Window owner = near instanceof Window w ? w : near == null ? null : SwingUtilities.getWindowAncestor(near);
        JDialog d = new JDialog(owner, "Add to group", Dialog.ModalityType.APPLICATION_MODAL);
        QuickGroup q = make.apply(d::dispose);
        d.setContentPane(q);
        d.setSize(460, 360);
        d.setLocationRelativeTo(near);
        SwingUtilities.invokeLater(q.search::requestFocusInWindow);
        d.setVisible(true);
    }

    /** Phim bam trong o go chu, de vua go vua chon duoc. */
    private void key(String key, Runnable todo) {
        search.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), "quick " + key);
        search.getActionMap().put("quick " + key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { todo.run(); }
        });
    }

    private int at(MouseEvent e) {
        int i = list.locationToIndex(e.getPoint());
        return i >= 0 && list.getCellBounds(i, i).contains(e.getPoint()) ? i : -1;
    }

    private void fill() {
        String typed = search.getText().strip();
        rows.clear();
        for (ApiGroup g : groups) if (g != now && has(g)) rows.addElement(new Row(g, "", size.applyAsInt(g), false));
        if (groups.stream().noneMatch(g -> g.name().equalsIgnoreCase(typed))) rows.addElement(new Row(null, typed, 0, false));
        if (now != null && has(now)) rows.addElement(new Row(now, "", size.applyAsInt(now), true));
        list.setSelectedIndex(0);
    }

    private boolean has(ApiGroup g) { return g.name().toLowerCase().contains(search.query()); }

    private void move(int by) {
        int to = Math.clamp(list.getSelectedIndex() + by, 0, rows.size() - 1);
        list.setSelectedIndex(to);
        list.ensureIndexIsVisible(to);
    }

    private void go() {
        Row r = list.getSelectedValue();
        if (r == null) return;
        done.run();
        if (!r.here) pick.accept(r.group == null ? Into.fresh(r.name) : Into.group(r.group));
    }
}
