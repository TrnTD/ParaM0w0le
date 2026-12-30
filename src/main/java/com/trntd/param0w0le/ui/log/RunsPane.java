package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.log.RunsModel.Row;
import com.trntd.param0w0le.ui.log.rows.KeepPlace;
import com.trntd.param0w0le.ui.log.rows.Tail;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Than cua khung log. Rong: bang cac lan scan ben trai, tung buoc ben phai. Hep: bam mot lan scan thi cac buoc hien ngay duoi no.
 * Khong chon gi thi xem lan scan moi nhat.
 */
final class RunsPane extends JPanel {

    private static final int WIDE = 1_100;
    /** Hep hon muc nay thi khong con cho cho cot Scan. */
    private static final int THIN = 780;

    private final UiState state;
    private final RunsModel model = new RunsModel();
    final RunsTable table;
    final StepsPane steps;
    private final Tail tail;
    private final NewPill pill;
    private final JSplitPane split;
    private final int divider;
    private List<LogRun> runs = List.of();
    private Set<LogLevel> levels = EnumSet.allOf(LogLevel.class);
    private boolean narrow;
    /** Lan scan dang mo khi khung hep. */
    private LogRun open;
    /** Lan scan moi nhat luc nguoi dung con dang xem cuoi bang. */
    private int seen;

    RunsPane(UiState state, LogActions actions) {
        super(new BorderLayout());
        this.state = state;
        Palette p = Palette.now();
        setBackground(p.panel());
        table = new RunsTable(model, e -> actions.finding(e) != null, this::paused, new RunsTable.Clicked() {
            @Override
            public void row(Row r) { if (r.step() == null) flip(r.run()); }

            @Override
            public void open(Row r) { actions.open(line(r, actions)); }
        });
        steps = new StepsPane(state, actions);
        JScrollPane scroll = Look.scroll(table, p.panel());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        tail = new Tail(scroll, table);
        pill = new NewPill(scroll, this::newest);
        pill.setPreferredSize(new Dimension(620, 200));
        steps.setPreferredSize(new Dimension(400, 200));
        split = Splits.sideBySide(pill, steps, 0.6);
        divider = split.getDividerSize();
        add(split);
        table.getSelectionModel().addListSelectionListener(e -> showSteps());
    }

    private boolean paused(LogRun r) {
        ApiEntry a = state.engine.api(r.apiId());
        return state.engine.paused() || a != null && a.paused();
    }

    /** Dong nen mo khi bam dup vao ca lan scan: thu duy nhat no tim thay, khong thi API cua no. */
    static LogEntry line(Row r, LogActions actions) {
        if (r.step() != null) return r.step();
        List<LogEntry> found = r.run().lines().stream().filter(e -> actions.finding(e) != null).toList();
        return found.size() == 1 ? found.get(0) : r.run().lines().stream().filter(e -> e.findingId() == 0).findFirst().orElse(r.run().last());
    }

    boolean narrow() { return narrow; }

    boolean opened(LogRun r) { return narrow && open == r; }

    /** Khung hep: mo hoac dong cac buoc cua mot lan scan. */
    void flip(LogRun r) {
        if (!narrow || r.scan() == null) return;
        open = open == r ? null : r;
        fill();
    }

    /** Quay ve cuoi bang va chay theo dong moi. */
    void newest() {
        table.clearSelection();
        steps.table.clearSelection();
        tail.toEnd();
        fill();
    }

    void show(List<LogRun> next, Set<LogLevel> on) {
        runs = next;
        levels = EnumSet.copyOf(on);
        fill();
    }

    private void fill() {
        if (!runs.contains(open)) open = null;
        List<Row> rows = new ArrayList<>(runs.size() + 8);
        for (LogRun r : runs) {
            rows.add(new Row(r, null));
            if (narrow && r == open) for (LogEntry e : r.lines(levels)) rows.add(new Row(r, e));
        }
        KeepPlace.during(table, model, !tail.following(), () -> model.show(rows));
        live();
    }

    /** Lan scan dang chay thi phan tram, so request va thoi gian doi lien tuc du khong co dong log moi. */
    void live() {
        if (tail.following()) seen = runs.isEmpty() ? 0 : runs.get(runs.size() - 1).key();
        int fresh = 0;
        for (int i = runs.size() - 1; i >= 0 && runs.get(i).key() > seen; i--) fresh++;
        pill.count(fresh);
        showSteps();
        if (runs.stream().anyMatch(LogRun::running)) table.repaint();
    }

    private void showSteps() {
        if (narrow) return;
        int row = table.getSelectionModel().getLeadSelectionIndex();
        LogRun next = table.getSelectedRowCount() == 0 ? latest() : model.at(table.isRowSelected(row) ? row : table.getSelectedRow()).run();
        steps.show(next, levels);
        table.current(next);
    }

    private LogRun latest() {
        // dang chon mot buoc de doc thi khong nhay sang lan scan khac
        if (steps.table.getSelectedRowCount() > 0 && runs.contains(steps.run())) return steps.run();
        for (int i = runs.size() - 1; i >= 0; i--) if (runs.get(i).scan() != null) return runs.get(i);
        return runs.isEmpty() ? null : runs.get(runs.size() - 1);
    }

    List<LogEntry> pickedLines(boolean everyLevel) {
        List<LogEntry> out = new ArrayList<>();
        List<Row> picked = table.picked();
        for (Row r : picked) {
            if (r.step() == null) out.addAll(everyLevel ? r.run().lines() : r.run().lines(levels));
            // ca lan scan da duoc chon thi cac buoc cua no da co roi
            else if (picked.stream().noneMatch(o -> o.step() == null && o.run() == r.run())) out.add(r.step());
        }
        return out;
    }

    Row one() { return table.getSelectedRowCount() == 1 ? model.at(table.getSelectedRow()) : null; }

    @Override
    public void doLayout() {
        boolean thin = getWidth() < WIDE;
        if (thin != narrow) {
            narrow = thin;
            // dang doc lan scan nao thi giu lan scan do khi khung doi co
            open = thin && table.getSelectedRowCount() == 1 ? table.picked().get(0).run() : null;
            steps.setVisible(!thin);
            split.setDividerSize(thin ? 0 : divider);
            table.current(null);
            fill();
            if (!thin) split.setDividerLocation((int) (getWidth() * 0.6));
        }
        table.narrow(getWidth() < THIN);
        super.doLayout();
    }
}
