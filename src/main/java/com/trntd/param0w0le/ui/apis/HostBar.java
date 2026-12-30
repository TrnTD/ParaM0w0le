package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.util.Text;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Hang tren cung cua tab APIs: dang xem host nao, ca host do da scan toi dau, va cac nut cho API dang tick. Nut hien ra o day thi bang ben duoi khong bi day xuong. Chua co API nao thi ca hang an di. */
final class HostBar extends JPanel {

    private final UiState state;
    private final JPanel left = new JPanel(new GridBagLayout());
    private final HostTotal total = new HostTotal();
    private Picker<String> pick;
    private List<String> labels = List.of();

    HostBar(UiState state, TickBar ticks) {
        super(new BorderLayout(26, 0));
        this.state = state;
        setOpaque(false);
        setBorder(Look.pad(8, 12, 4, 12));
        left.setOpaque(false);
        add(left, BorderLayout.WEST);
        add(total);
        JPanel line = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        line.setOpaque(false);
        for (Component c : ticks.parts()) line.add(c);
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(line);
        add(right, BorderLayout.EAST);
    }

    void refresh(List<ApiEntry> here) {
        List<ApiEntry> all = List.copyOf(state.engine.apis());
        List<String> hosts = new ArrayList<>(new TreeSet<>(all.stream().map(a -> a.req().service().origin()).toList()));
        List<String> next = hosts.stream().map(h -> h + "  (" + Text.plural(all.stream().filter(a -> a.req().service().origin().equals(h)).count(), "API") + ")").toList();
        if (!next.equals(labels) || pick == null) {
            labels = next;
            build(hosts);
        }
        if (!hosts.isEmpty() && !state.host().equals(pick.value())) pick.pick(state.host());
        setVisible(!all.isEmpty());
        total.setVisible(!here.isEmpty());
        total.show(here, state.engine.paused());
    }

    private void build(List<String> hosts) {
        left.removeAll();
        pick = new Picker<String>(() -> state.host(pick.value())).steady().atMost(460);
        pick.getAccessibleContext().setAccessibleName("Host");
        for (int i = 0; i < hosts.size(); i++) pick.item(labels.get(i), hosts.get(i));
        pick.setEnabled(hosts.size() > 1);
        if (!hosts.isEmpty()) left.add(pick);
        left.revalidate();
        left.repaint();
    }
}
