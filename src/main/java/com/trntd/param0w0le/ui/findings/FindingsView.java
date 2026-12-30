package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.PickedBar;
import com.trntd.param0w0le.ui.kit.SideRow;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.kit.SpreadRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.UndoButton;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Tab Findings: moi input mot dong, gop cac API cung bi. */
public final class FindingsView extends JPanel implements Refreshable {

    private final UiState state;
    private final FindingActions act;
    private final FindingSender send;
    private final FindingsMemory memory;
    private final FindingTable table = new FindingTable(this::picked);
    final FilterBar filters;
    private final FlatButton export = new MenuButton("Export", this::exportMenu);
    private final PickedBar pickedBar = new PickedBar(m -> act().highlight(pickedFinds(), m), () -> act().note(pickedFinds()), this::deletePicked);
    private final WrapText line = new WrapText("");
    private final FlatButton clear = new FlatButton("Clear filters", this::clearFilters).small();
    private final SideRow status = new SideRow(line, clear);
    private final UndoButton undo;
    private final FindingPanel detail;
    private final ProofPanel proof;
    private String key = "";

    public FindingsView(UiState state) {
        super(new BorderLayout());
        this.state = state;
        this.act = new FindingActions(state, this, state.undoFinds);
        this.send = new FindingSender(state, this);
        this.memory = FindingsMemory.of(state);
        this.filters = new FilterBar(state, memory, this::filtersChanged);
        this.detail = new FindingPanel(state, this::shownWith);
        this.proof = new ProofPanel(state, act, send, this::shownWith);
        this.undo = new UndoButton(state.undoFinds);
        table.getRowSorter().setSortKeys(memory.sort);
        table.getRowSorter().addRowSorterListener(e -> memory.sort = List.copyOf(table.getRowSorter().getSortKeys()));
        FindingMenu.attach(table, act, send, filters, this::markWrong);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1 && table.rowAtPoint(e.getPoint()) >= 0) send.openApi(table.lead().first());
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"), "find");
        getActionMap().put("find", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { filters.search.requestFocusInWindow(); }
        });

        Stack top = new Stack();
        top.setBorder(Look.pad(8, 12, 6, 12));
        top.put(new SpreadRow(new ButtonRow(filters.parts()), new ButtonRow(export, pickedBar, undo)), 0);
        top.put(status, 5);
        JPanel list = Look.panel(Palette.now().bg());
        list.add(top, BorderLayout.NORTH);
        list.add(Look.scroll(table, Palette.now().bg()));
        list.setPreferredSize(new Dimension(800, 330));
        detail.setPreferredSize(new Dimension(330, 400));
        proof.setPreferredSize(new Dimension(1100, 400));
        JPanel low = Look.panel(Palette.now().panel());
        low.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Palette.now().line()));
        low.add(Splits.sideBySide(detail, proof, 0));
        proof.keys(low);
        low.setPreferredSize(new Dimension(800, 420));
        add(Splits.stacked(list, low, 0.45));
    }

    private FindingActions act() { return act; }

    private List<Finding> pickedFinds() { return table.pickedFinds(); }

    private void deletePicked() {
        act.delete(table.pickedFinds());
        table.requestFocusInWindow();
    }

    /** Dong vua danh dau co the bien mat, chon dong ke tiep de duyet tiep bang ban phim. */
    private void markWrong(boolean wrong) {
        act.falsePositive(table.pickedFinds(), wrong);
        if (table.getSelectedRow() < 0 && table.getRowCount() > 0) open(table.place());
    }

    private void picked() {
        InputGroup lead = table.lead();
        if (lead != null && !lead.all().contains(state.finding())) state.select(lead.first()); else describe();
    }

    /** Nhung ket qua cung input ma bang dang cho thay, de cot phai khong dong toi thu dang bi loc di. */
    private List<Finding> shownWith(Finding f) {
        FindingFilter now = filters.value();
        return state.engine.findings().all().stream().filter(x -> x.groupKey().equals(f.groupKey()) && (now.matches(x) || !now.matches(f))).toList();
    }

    private void clearFilters() { filters.clear(); }

    /** Ket qua dang mo vua bi loc di thi mo dong con thay, de hai ben khong noi hai chuyen khac nhau. */
    private void filtersChanged() {
        refresh();
        Finding open = state.finding();
        if (open == null || table.getRowCount() == 0 || rowOf(open) >= 0) return;
        open(Math.max(0, table.getSelectedRow()));
    }

    /** Dong dang hien ket qua nay, am neu bo loc giau no. */
    private int rowOf(Finding f) { return filters.value().matches(f) ? table.rowOf(f.groupKey()) : -1; }

    private void open(int row) {
        table.pick(row, true);
        state.select(table.at(row).first());
    }

    private void exportMenu(JPopupMenu m) {
        section(m, "All shown", table.shownFinds());
        List<Finding> chosen = table.pickedFinds();
        if (!chosen.isEmpty() && table.getSelectedRowCount() < table.getRowCount()) section(m, "Selected", chosen);
    }

    private void section(JPopupMenu m, String title, List<Finding> finds) {
        var head = Look.soft(title + ": " + Text.plural(finds.size(), "find"));
        head.setBorder(Look.pad(6, 10, 2, 10));
        m.add(head);
        send.exports(() -> finds).forEach(m::add);
    }

    @Override
    public void refresh() {
        List<Finding> all = state.engine.findings().all();
        filters.refresh(all);
        // dang giu chuot chon dong thi khong dung vao bang, lan ve ngay sau khi tha se lam
        if (!table.held()) {
            show(all);
            follow();
        }
        describe();
        detail.refresh();
        proof.show(null, state.finding());
        undo.refresh();
    }

    private void show(List<Finding> all) {
        List<InputGroup> next = new ArrayList<>(InputGroup.of(all.stream().filter(filters.value()).toList()));
        next.sort(Comparator.comparing((InputGroup g) -> g.first().severity()).thenComparing(g -> -g.size()).thenComparing(g -> g.first().id()));
        String k = keyOf(next);
        if (key.equals(k)) return;
        key = k;
        table.rows(next);
    }

    private static String keyOf(List<InputGroup> rows) {
        StringBuilder k = new StringBuilder();
        for (InputGroup g : rows) {
            for (Finding f : g.all()) k.append(f.id()).append('+');
            k.append('w').append(g.wrong()).append(g.mark().ordinal()).append(g.note()).append(',');
        }
        return k.toString();
    }

    /** Giu bang va ket qua dang mo khop nhau. */
    private void follow() {
        Finding open = state.finding();
        if (open == null && memory.openId != 0 && table.getRowCount() > 0 && state.engine.findings().byId(memory.openId) == null) {
            // ket qua dang mo vua bi xoa
            memory.openId = 0;
            open(table.getSelectedRow() >= 0 ? table.getSelectedRow() : table.place());
            return;
        }
        boolean other = open != null && memory.openId != open.id();
        memory.openId = open == null ? 0 : open.id();
        int row = open == null ? -1 : rowOf(open);
        if (row >= 0) {
            if (!table.isRowSelected(row)) table.pick(row, other);
        } else if (open != null && table.getSelectedRow() >= 0) {
            // no khong con trong bang. Vua duoc mo tu noi khac thi de yen no, con khong thi mo dong van dang chon
            if (other) table.pickNothing(); else state.select(table.lead().first());
        }
    }

    private void describe() {
        List<Finding> all = state.engine.findings().all();
        FindingFilter f = filters.value();
        List<Finding> chosen = table.pickedFinds();
        pickedBar.show(table.getSelectedRowCount(), !InputGroup.noteOf(chosen).isEmpty(), chosen.size() > 1 ? "Delete " + chosen.size() + " finds" : "Delete");
        export.setEnabled(table.getRowCount() > 0);
        clear.setVisible(f.active() && !all.isEmpty());
        line.text(FindingsLine.text(all, f, table, state.finding()));
    }
}
