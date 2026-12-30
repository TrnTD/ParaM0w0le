package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Component;
import java.util.List;

/** Cac nut cho nhung API dang tick: gom nhom, vao nhom, ra khoi nhom. Xoa nam o chuot phai. Khong tick gi thi an het. */
final class TickBar {

    private final UiState state;
    private final Groups groups;
    private final JLabel count = Look.label("", Look.bold(0), Tone.ROSE.strong());
    private final FlatButton group;
    private final MenuButton into;
    private final FlatButton out;
    private final FlatButton clear;

    TickBar(UiState state, GroupActions act, Runnable clearTicks) {
        this.state = state;
        this.groups = state.engine.groups();
        group = new FlatButton("Group them", FlatButton.Style.PRIMARY, () -> act.create(on())).small();
        group.setToolTipText("Run these APIs as one group, in the order you ticked them");
        into = new MenuButton("Add to group", b -> open(b, act)).small();
        out = new FlatButton("Take out of group", () -> act.leave(on())).small();
        clear = new FlatButton("Clear ticks", clearTicks).small();
    }

    Component[] parts() { return new Component[]{count, group, into, out, clear}; }

    /** Theo thu tu nguoi dung tick. */
    private List<ApiEntry> on() { return state.ticked.inOrder(state.here()); }

    private void open(JComponent near, GroupActions act) {
        JPopupMenu m = new JPopupMenu();
        for (ApiGroup g : groups.on(state.host())) {
            JMenuItem i = new JMenuItem();
            i.putClientProperty("html.disable", Boolean.TRUE);
            i.setText(g.name());
            i.addActionListener(e -> act.into(g, on(), null));
            m.add(i);
        }
        m.show(near, 0, near.getHeight() + 2);
    }

    /** shown: cac API qua duoc bo loc. */
    void refresh(List<ApiEntry> shown) {
        List<ApiEntry> on = on();
        boolean any = !on.isEmpty();
        long hidden = on.stream().filter(a -> !shown.contains(a)).count();
        count.setText(Text.plural(on.size(), "API") + " ticked" + (hidden > 0 ? ", " + hidden + " not shown" : ""));
        group.text(on.size() == 1 ? "Group it" : "Group them");
        for (Component c : parts()) c.setVisible(any);
        into.setVisible(any && !groups.on(state.host()).isEmpty());
        out.setVisible(any && on.stream().anyMatch(a -> groups.of(a) != null));
    }
}
