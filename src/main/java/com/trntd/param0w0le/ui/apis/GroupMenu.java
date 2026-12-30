package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.util.Text;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Menu cua mot nhom: nut "..." , chuot phai tren dong ten nhom, va menu con trong menu cua API. */
final class GroupMenu {

    private final UiState state;
    private final GroupActions act;
    private final Consumer<ApiGroup> add;
    private final Supplier<List<ApiEntry>> shown;
    private Consumer<ApiGroup> rename = g -> { };

    /** add: mo hop thoai Add APIs da chon san nhom nay. */
    GroupMenu(UiState state, GroupActions act, Consumer<ApiGroup> add, Supplier<List<ApiEntry>> shown) {
        this.state = state;
        this.act = act;
        this.add = add;
        this.shown = shown;
    }

    void rename(Consumer<ApiGroup> r) { rename = r; }

    void show(JComponent on, int x, int y, ApiGroup g) {
        JPopupMenu m = new JPopupMenu();
        items(g).forEach(m::add);
        m.show(on, x, y);
    }

    List<Component> items(ApiGroup g) {
        List<Component> out = new ArrayList<>();
        List<ApiEntry> all = state.engine.groups().members(g);
        out.add(item("Rename", true, () -> rename.accept(g)));
        out.add(item("Add APIs to this group", true, () -> add.accept(g)));
        out.add(new JPopupMenu.Separator());
        out.add(title("How this group runs"));
        out.add(choice("One by one, in order", g.mode() == ApiGroup.Mode.ONE, () -> act.mode(g, ApiGroup.Mode.ONE)));
        out.add(choice("All at once", g.mode() == ApiGroup.Mode.ALL, () -> act.mode(g, ApiGroup.Mode.ALL)));
        out.add(title("If a scan fails"));
        out.add(choice("Go on to the next one", g.fail() == ApiGroup.Fail.GO, () -> act.fail(g, ApiGroup.Fail.GO)));
        out.add(choice("Stop the group", g.fail() == ApiGroup.Fail.STOP, () -> act.fail(g, ApiGroup.Fail.STOP)));
        out.add(new JPopupMenu.Separator());
        if (!all.isEmpty()) out.add(item("Ungroup, keep the APIs", true, () -> act.drop(g)));
        JMenuItem gone = item(all.isEmpty() ? "Remove the group" : "Remove the group and its " + Text.plural(all.size(), "API"), true, () -> act.remove(g, shown.get()));
        gone.setForeground(Tone.RED.strong());
        out.add(gone);
        return out;
    }

    private static JMenuItem item(String text, boolean on, Runnable action) {
        JMenuItem i = new JMenuItem();
        i.putClientProperty("html.disable", Boolean.TRUE);
        i.setText(text);
        i.setEnabled(on);
        i.addActionListener(e -> action.run());
        return i;
    }

    private static JMenuItem choice(String text, boolean on, Runnable action) {
        JCheckBoxMenuItem i = new JCheckBoxMenuItem(text, on);
        i.addActionListener(e -> action.run());
        return i;
    }

    private static JLabel title(String text) {
        JLabel l = Look.soft(text);
        l.setBorder(Look.pad(6, 10, 2, 10));
        return l;
    }
}
