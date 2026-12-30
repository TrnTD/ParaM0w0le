package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.add.AddDialog;
import com.trntd.param0w0le.ui.findings.FindRail;
import com.trntd.param0w0le.ui.findings.FindingActions;
import com.trntd.param0w0le.ui.findings.FindingSender;
import com.trntd.param0w0le.ui.findings.ProofPanel;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.ui.setup.Setup;
import com.trntd.param0w0le.ui.setup.SetupWindow;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.KeyStroke;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/** Tab APIs: bang API o tren, ket qua cua API dang mo cung request va response o duoi. */
public final class ApisView extends JPanel implements Refreshable {

    /** Bang tu cao vua du dong, nhung khong qua phan nay cua man hinh. */
    private static final double MOST = 0.6;

    private final UiState state;
    private final HostBar host;
    private final ApiBar bar;
    private final ApiGrid grid;
    private final ApiGridHead head;
    private final CardLayout cards = new CardLayout();
    private final JPanel table = new JPanel(cards);
    private final JPanel top;
    private final JSplitPane split;
    private final WrapText none = new WrapText("");
    private final FlatButton clear;
    private final ActionLine line;
    private final FindRail rail;
    private final ProofPanel proof;
    private final TickBar ticks;
    private final SetupWindow window;
    private final NamesWindow names;

    public ApisView(UiState state) {
        super(new BorderLayout());
        this.state = state;
        Palette p = Palette.now();
        Setup setup = new Setup(state, this);
        ApiActions apis = new ApiActions(state, this);
        GroupActions groups = new GroupActions(state, apis, setup);
        GroupMenu groupMenu = new GroupMenu(state, groups, g -> new AddDialog(this, state, g).setVisible(true), this::shown);
        FindingActions act = new FindingActions(state, this, state.undo);
        grid = new ApiGrid(state, groups, this::openSetup, groupMenu, f -> act.falsePositive(List.of(f), false));
        groups.naming(grid.editor::open);
        groupMenu.rename(grid.editor::open);
        names = new NamesWindow(state, this);
        RowMenu menu = new RowMenu(grid);
        MenuButton more = new MenuButton("More", menu::openUnder);
        new ApiMenu(state, apis, setup, groups, groupMenu, grid::shown).fill(menu, grid, this::openSetup, names::open);
        window = new SetupWindow(state, setup, this, menu::openUnder, grid::clearTicks);
        ticks = new TickBar(state, groups, grid::clearTicks);
        host = new HostBar(state, ticks);
        bar = new ApiBar(state, this::refresh, groups::fresh);
        clear = new FlatButton("Clear search and filters", bar::clear);
        line = new ActionLine(state, this::openSetup, more);
        proof = new ProofPanel(state, act, new FindingSender(state, this), List::of);
        apis.seen(proof::of);
        rail = new FindRail(state, act, proof::menu);

        head = new ApiGridHead(grid, state.table, this::refresh);
        JScrollPane scroll = Look.scroll(grid, p.bg());
        scroll.setColumnHeaderView(head);
        scroll.getColumnHeader().setBackground(p.bg());
        // so dong chu cua duong dan tuy be rong, nen keo cua so thi do lai
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) { refresh(); }
        });
        Stack empty = new Stack();
        empty.setBorder(Look.pad(24, 14, 12, 14));
        empty.put(none, 0);
        empty.put(Look.row(0, clear), 10);
        table.setBackground(p.bg());
        table.add(scroll, "table");
        JPanel hold = Look.panel(p.bg());
        hold.add(empty, BorderLayout.NORTH);
        table.add(hold, "none");

        top = Look.panel(p.bg());
        Stack bars = new Stack();
        bars.put(host, 0);
        bars.put(bar, 0);
        top.add(bars, BorderLayout.NORTH);
        top.add(table);
        rail.setPreferredSize(new Dimension(330, 300));
        proof.setPreferredSize(new Dimension(1100, 300));
        JPanel low = Look.panel(p.panel());
        low.add(line, BorderLayout.NORTH);
        low.add(Splits.sideBySide(rail, proof, 0));
        proof.keys(low);
        top.setPreferredSize(new Dimension(800, 330));
        low.setPreferredSize(new Dimension(800, 420));
        split = Splits.stacked(top, low, 0.45);
        // tu keo mot lan thi giu nguyen, bam dup vao vach thi bang lai tu cao vua du
        if (split.getUI() instanceof BasicSplitPaneUI ui) ui.getDivider().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { state.table.split = true; }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 2) return;
                state.table.split = false;
                refresh();
            }
        });
        add(split);

        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"), "find");
        getActionMap().put("find", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { bar.search.requestFocusInWindow(); }
        });
        // cua so rieng phai di theo tab: sang tab khac thi an, quay lai thi hien
        addHierarchyListener(e -> { if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) window.follow(isShowing()); });
    }

    private List<ApiEntry> shown() { return grid.shown(); }

    private void openSetup() { window.open(); }

    /** Bo cua so rieng truoc khi giao dien duoc dung lai. */
    public void close() {
        window.close();
        names.close();
        proof.close();
    }

    @Override
    public void refresh() {
        List<ApiEntry> all = state.here();
        Found found = new Found(state.engine.findings().all());
        List<ApiGroup> groups = state.engine.groups().on(state.host());
        boolean any = !groups.isEmpty();
        TableView v = grid.view;
        v.found = found;
        v.paused = state.engine.paused();
        v.open = state.finding();
        v.byOrder = state.table.byOrder(any);
        int width = grid.getParent() == null || grid.getParent().getWidth() == 0 ? 900 : grid.getParent().getWidth();
        v.cols = ColFit.fit(grid, width, all, found, any, state.table.widths);
        List<ApiEntry> shown = all.stream().filter(a -> bar.filters.test(a, found.list(a), v.paused))
                .sorted(ApiSort.by(state.table.sort(any), state.table.down, found)).toList();
        grid.show(ApiLine.of(shown, state.engine.groups(), groups, v.byOrder, state.table.folded));
        head.repaint();
        host.refresh(all);
        bar.refresh(all, shown, found);
        ticks.refresh(shown);
        // chua co API nao thi van hien cac nhom trong, de biet da tao nhung gi
        boolean empty = shown.isEmpty() && (!all.isEmpty() || !any);
        none.text(all.isEmpty() ? "No APIs yet. Press Add APIs to pick them from Burp's site map or paste a request. You can also right-click any request in Burp. To plan ahead, press New group and name your groups first." : "No API matches.");
        clear.setVisible(!all.isEmpty() && bar.filtering());
        cards.show(table, empty ? "none" : "table");
        line.refresh();
        rail.refresh(state.api());
        proof.show(state.api(), state.api() == null ? null : state.finding());
        window.refresh();
        names.refresh();
        fit(empty);
    }

    /** It API thi bang thap lai, nhuong cho cho request va response. */
    private void fit(boolean empty) {
        if (state.table.split || split.getHeight() == 0) return;
        int need = top.getComponent(0).getPreferredSize().height + (empty ? 110 : head.getPreferredSize().height + grid.getPreferredSize().height + 4);
        int at = Math.clamp(need, 160, (int) Math.max(160, split.getHeight() * MOST));
        if (split.getDividerLocation() != at) split.setDividerLocation(at);
    }
}
