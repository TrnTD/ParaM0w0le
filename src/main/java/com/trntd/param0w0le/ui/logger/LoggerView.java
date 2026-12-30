package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.log.rows.KeepPlace;

import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Tab Logger: moi request cac scan da gui, kem response. */
public final class LoggerView extends JPanel implements Refreshable, LoggerEdits.Host {

    /** Giu phim mui ten thi cho dung lai moi doc tin nhan, bam tung cai mot thi hien ngay. */
    private static final int READING_MS = 90;

    private final UiState state;
    private final RequestLog log;
    private final LoggerMemory memory;
    private final LoggerModel model;
    private final LoggerTable table;
    final LoggerColumns columns;
    final LoggerFilters filters;
    private final ExchangePanel detail;
    private final BulkBar bulk = new BulkBar();
    final LoggerEdits edits;
    final LoggerSends sends;
    final LoggerMenu menu;
    private final LoggerTop top;
    private final Timer reading = new Timer(READING_MS, e -> openPicked());
    /** Da doc nhung chua loc xong, chi co khi phai tim trong noi dung tin nhan. */
    private final List<LoggedRequest> waiting = new ArrayList<>();
    private LoggerFilter filter;
    private LoggerSearch searching;
    private long lastOpened;
    private boolean quiet;

    public LoggerView(UiState state) {
        super(new BorderLayout());
        this.state = state;
        this.log = state.engine.requests();
        this.memory = LoggerMemory.of(state);
        this.model = new LoggerModel(log);
        this.table = new LoggerTable(model);
        this.columns = new LoggerColumns(table, memory);
        this.filters = new LoggerFilters(state, memory, this::rebuild);
        this.filter = filters.wanted();
        this.detail = new ExchangePanel(state);
        this.edits = new LoggerEdits(state, table, model, memory, this);
        this.sends = new LoggerSends(state, table, bulk);
        this.menu = new LoggerMenu(state, table, filters, edits, sends, bulk);
        this.top = new LoggerTop(filters, edits, bulk, this::toggleFollow, this::toggleRecording, this::exportMenu);
        menu.attach(columns, memory, () -> searching != null);
        reading.setRepeats(false);
        top.follow(memory.follow);
        layOut(wireTable());
        if (memory.open != null) reopen(memory.open);
    }

    private void layOut(JScrollPane rows) {
        JPanel box = Look.panel(Palette.now().bg());
        box.setBorder(Look.pad(0, 16, 0, 12));
        box.add(rows);
        JPanel upper = Look.panel(Palette.now().bg());
        upper.add(top, BorderLayout.NORTH);
        upper.add(box);
        upper.setPreferredSize(new Dimension(800, 330));
        detail.setPreferredSize(new Dimension(800, 250));
        add(Splits.stacked(upper, detail, 0.55));
    }

    private JScrollPane wireTable() {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (quiet || e.getValueIsAdjusting()) return;
            if (table.picked() == null) {
                describe();
                return;
            }
            // dang doc mot dong thi thoi chay theo dong moi
            follow(false);
            memory.open = table.picked();
            describe();
            if (System.nanoTime() - lastOpened > 2 * READING_MS * 1_000_000L) openPicked();
            else reading.restart();
        });
        table.addMouseWheelListener(e -> {
            if (e.getWheelRotation() < 0) follow(false);
            table.getParent().dispatchEvent(SwingUtilities.convertMouseEvent(table, e, table.getParent()));
        });
        JScrollPane rows = Look.scroll(table, Palette.now().bg());
        rows.getVerticalScrollBar().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { follow(false); }
        });
        return rows;
    }

    private void openPicked() {
        LoggedRequest r = table.picked();
        if (r == null) return;
        memory.open = r;
        detail.show(r, filters.marker());
        lastOpened = System.nanoTime();
    }

    /** Giao dien vua dung lai: mo lai dong dang doc. */
    private void reopen(LoggedRequest r) {
        quietly(this::pull);
        quietly(() -> table.pick(List.of(r)));
        detail.show(r, filters.marker());
    }

    private void quietly(Runnable r) {
        boolean before = quiet;
        quiet = true;
        r.run();
        quiet = before;
    }

    private void follow(boolean v) {
        memory.follow = v;
        top.follow(v);
    }

    private void toggleFollow() {
        follow(!memory.follow);
        if (memory.follow) table.toNewest();
    }

    private void toggleRecording() {
        state.settings.set(null, "log requests", !state.settings.on("log requests"));
        state.refresh();
    }

    private void exportMenu(JComponent under) {
        if (bulk.busy() || table.getRowCount() == 0) return;
        JMenu m = new JMenu();
        menu.fillExport(m, false);
        m.getPopupMenu().show(under, 0, under.getHeight() + 2);
    }

    @Override
    public void refresh() {
        filters.refresh();
        int asked = state.takeLoggerApi();
        // API dang chon co the da doi o tab khac, hoac API dang loc vua bi xoa
        if (asked != 0) filters.show(asked);
        else if (filter.apiId() != filters.wanted().apiId()) rebuild();
        else rowsChanged();
    }

    @Override
    public void rowsChanged() {
        pull();
        describe();
    }

    @Override
    public void tagsChanged() {
        if (filter.readsTags()) rebuild();
        table.repaint();
        describe();
    }

    @Override
    public void closed() {
        detail.show(null, "");
        memory.open = null;
    }

    @Override
    public LoggedRequest open() { return detail.shown(); }

    /** Doc phan moi va bo phan da xoa. Dang tim do thi phan moi cho lan tim sau. */
    private void pull() { keepingPlace(() -> take(model.pull())); }

    private void keepingPlace(Runnable change) {
        quietly(() -> KeepPlace.during(table, model, !memory.follow, change));
        if (memory.follow) table.toNewest();
    }

    private void take(List<LoggedRequest> fresh) {
        if (!filter.slow()) {
            add(fresh.stream().filter(filter).toList());
            return;
        }
        waiting.addAll(fresh);
        if (searching != null || waiting.isEmpty()) return;
        searching = new LoggerSearch(filter, List.copyOf(waiting), (done, found) -> {
            if (done != searching) return;
            searching = null;
            keepingPlace(() -> add(found));
            describe();
        });
        waiting.clear();
        searching.execute();
    }

    private void add(List<LoggedRequest> more) {
        model.add(more);
        LoggedRequest r = memory.open;
        if (more.isEmpty() || table.getSelectedRow() >= 0 || r == null || model.indexOf(r.id()) < 0) return;
        // dong dang doc vua hien lai sau khi bo loc doi, hay sau khi hoan tac
        KeepPlace.pick(table, model, new int[]{r.id()}, r.id());
        detail.show(r, filters.marker());
    }

    /** Loc lai tu dau. */
    private void rebuild() {
        if (searching != null) searching.cancel(false);
        searching = null;
        waiting.clear();
        filter = filters.wanted();
        keepingPlace(() -> {
            model.reset();
            take(model.pull());
        });
        // dong dang mo bi loc di thi mo dong dang chon con hien, khong co thi de trong, de khung duoi khop voi bang
        if (detail.shown() != null && model.indexOf(detail.shown().id()) < 0) {
            if (table.picked() == null) detail.show(null, ""); else openPicked();
        }
        describe();
    }

    private void describe() {
        boolean on = state.settings.on("log requests");
        columns.notes(log.hasNotes());
        top.show(on, table.getRowCount(), table.getSelectedRowCount(), edits.noted(),
                LoggerNote.text(log, on, table.getRowCount(), table.getSelectedRowCount(), searching != null, filters.onlyApi()));
    }
}
