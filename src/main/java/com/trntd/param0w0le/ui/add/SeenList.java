package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.ui.BurpActions.Seen;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.LongPicker;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.util.Text;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Danh sach request trong site map cua Burp de tick chon. */
final class SeenList extends JPanel {

    private final UiState state;
    private final Runnable onChange;
    private final DefaultListModel<Seen> model = new DefaultListModel<>();
    private final JList<Seen> list = new JList<>(model);
    private final SearchField search = new SearchField("Search path or host", 14, this::fill);
    private final LongPicker<String> host = new LongPicker<>("Every host", "", String::toString, this::fill);
    private final Picker<String> method = new Picker<>(this::fill);
    private final Picker<SeenOrder> order = new Picker<SeenOrder>(this::fill).steady();
    private final FlatButton scope = new FlatButton("In scope only", null);
    private final FlatButton files = new FlatButton("Show images and scripts", null);
    private final FlatButton old = new FlatButton("Show ones already added", null);
    private final FlatButton all = new FlatButton("Select all shown", () -> pick(shown(), true)).small();
    private final FlatButton none = new FlatButton("Select none", () -> pick(List.copyOf(picked()), false)).small();
    private final FlatButton invert = new FlatButton("Invert", () -> flip(shown())).small();
    private final JLabel note = Look.soft("Reading the site map…");
    private final Set<Seen> picked = new LinkedHashSet<>();
    private Set<String> have = Set.of();
    private List<Seen> seen;

    SeenList(UiState state, Runnable onChange) {
        super(new BorderLayout(0, 8));
        this.state = state;
        this.onChange = onChange;
        setOpaque(false);
        Palette p = Palette.now();
        method.item("Any method", "");
        for (SeenOrder o : SeenOrder.values()) order.item(o.label, o);
        for (FlatButton b : new FlatButton[]{scope, files, old}) {
            b.addActionListener(e -> {
                b.on(!b.on());
                fill();
            });
        }
        add(new ButtonRow(host, search, method, order, scope, files, old), BorderLayout.NORTH);
        list.setBackground(p.raise());
        list.setFixedCellHeight(getFontMetrics(Look.font()).getHeight() + 9);
        list.setCellRenderer(new SeenRow(picked::contains, s -> have.contains(SeenFilter.key(s)), () -> host.value().isEmpty()));
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { press(e); }
        });
        menu(new RowMenu(list));
        JScrollPane s = Look.scroll(list, p.raise());
        s.setBorder(BorderFactory.createLineBorder(p.line()));
        s.setPreferredSize(new Dimension(400, 210));
        add(s);
        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.add(note);
        foot.add(Look.row(6, all, none, invert), BorderLayout.EAST);
        add(foot, BorderLayout.SOUTH);
        changed();
        read();
    }

    /** Site map lon doc mat vai giay, nen doc o luong khac. */
    private void read() {
        Thread.ofVirtual().start(() -> {
            List<Seen> found;
            try {
                found = SeenFilter.unique(state.burp.siteMap());
            } catch (RuntimeException e) {
                SwingUtilities.invokeLater(() -> note.setText("Couldn't read the site map: " + e.getMessage()));
                return;
            }
            SwingUtilities.invokeLater(() -> loaded(found));
        });
    }

    private void menu(RowMenu m) {
        m.item(() -> picked.containsAll(list.getSelectedValuesList()) ? "Untick" : "Tick", "SPACE", () -> !list.isSelectionEmpty(), () -> toggle(list.getSelectedValuesList()));
        m.item("Tick only these", null, () -> !list.isSelectionEmpty(), () -> {
            picked.clear();
            pick(list.getSelectedValuesList(), true);
        });
        m.separator();
        m.item("Tick all shown", null, () -> !model.isEmpty(), () -> pick(shown(), true));
        m.item("Invert ticks", null, () -> !model.isEmpty(), () -> flip(shown()));
        m.separator();
        m.item("Copy URLs", "control C", () -> !list.isSelectionEmpty(), () -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(list.getSelectedValuesList().stream().map(s -> s.origin() + s.path()).distinct().collect(Collectors.joining("\n"))), null));
        m.item("Select all rows", "control A", () -> !model.isEmpty(), () -> list.setSelectionInterval(0, model.size() - 1));
    }

    /** Bam vao o tick hoac bam dup vao dong thi tick. Bam thuong chi chon dong, de con chon nhieu dong mot luc. */
    private void press(MouseEvent e) {
        int i = list.locationToIndex(e.getPoint());
        if (i < 0 || !SwingUtilities.isLeftMouseButton(e) || !list.getCellBounds(i, i).contains(e.getPoint())) return;
        if (e.getX() < SeenRow.BOX || e.getClickCount() == 2) toggle(List.of(model.get(i)));
    }

    void loaded(List<Seen> found) {
        have = SeenFilter.have(state.engine.apis());
        seen = found;
        List<String> hosts = seen.stream().map(Seen::origin).distinct().sorted().toList();
        host.items(hosts);
        seen.stream().map(Seen::method).distinct().sorted().forEach(m -> method.item(m, m));
        // dang lam target nao thi mo san target do
        if (state.api() != null && hosts.contains(state.api().req().service().origin())) host.pick(state.api().req().service().origin());
        fill();
    }

    List<Seen> shown() { return Collections.list(model.elements()); }

    private void fill() {
        if (seen == null) return;
        SeenFilter f = new SeenFilter(host.value(), method.value(), search.query(), files.on(), old.on(), scope.on(), order.value());
        List<Seen> keep = list.getSelectedValuesList();
        List<Seen> next = f.apply(seen, have);
        model.clear();
        model.addAll(next);
        Set<Seen> again = new HashSet<>(keep);
        if (!again.isEmpty()) for (int i = 0; i < next.size(); i++) if (again.contains(next.get(i))) list.addSelectionInterval(i, i);
        changed();
    }

    private boolean known(Seen s) { return have.contains(SeenFilter.key(s)); }

    void pick(Collection<Seen> which, boolean on) {
        for (Seen s : which) if (!on) picked.remove(s); else if (!known(s)) picked.add(s);
        changed();
    }

    /** Dang tick het thi bo tick het, khong thi tick cho du. */
    void toggle(List<Seen> which) { pick(which, !picked.containsAll(which.stream().filter(s -> !known(s)).toList())); }

    void flip(List<Seen> which) {
        List<Seen> on = new ArrayList<>(which.stream().filter(s -> !picked.contains(s)).toList());
        which.forEach(picked::remove);
        pick(on, true);
    }

    private void changed() {
        all.setEnabled(!model.isEmpty());
        invert.setEnabled(!model.isEmpty());
        none.setEnabled(!picked.isEmpty());
        if (seen != null) {
            long hidden = old.on() ? 0 : seen.stream().filter(this::known).count();
            note.setText(seen.isEmpty() ? "Burp's site map is empty. Browse the app first, or paste a request below."
                    : (model.isEmpty() ? "Nothing matches" : Text.plural(model.size(), "API") + " shown") + ", " + String.format("%,d", picked.size()) + " ticked"
                    + (hidden > 0 ? String.format(". %,d already in your list", hidden) : ""));
        }
        list.repaint();
        onChange.run();
    }

    Set<Seen> picked() { return picked; }
}
