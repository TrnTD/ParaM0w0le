package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SideRow;
import com.trntd.param0w0le.ui.kit.Spans;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.log.rows.KeepPlace;
import com.trntd.param0w0le.ui.log.rows.Tail;
import com.trntd.param0w0le.util.Text;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Set;

/** Khung ben phai cua log: tung buoc cua mot lan scan. */
final class StepsPane extends JPanel {

    private final UiState state;
    private final LogModel model = new LogModel();
    final LogTable table;
    private final Tail tail;
    /** Ten lan scan va tong ket. Khung hep thi tu cat bot, hai nut ben phai luon con du. */
    private final Spans title = new Spans("  ");
    private final JLabel hidden = Look.soft("The filters hide every line of this scan.");
    private final FlatButton open;
    private final FlatButton requests = new FlatButton("Show requests", this::requests).small();
    private final SideRow head;
    private LogRun run;

    StepsPane(UiState state, LogActions actions) {
        super(new BorderLayout());
        this.state = state;
        Palette p = Palette.now();
        setBackground(p.panel());
        open = new FlatButton("Open API", () -> actions.open(run.apiId())).small();
        head = new SideRow(title, Look.row(6, open, requests));
        head.setBorder(Look.pad(2, 16, 4, 12));
        hidden.setBorder(Look.pad(4, 16, 4, 12));
        table = new LogTable(model, e -> actions.finding(e) != null, actions::open);
        JScrollPane scroll = Look.scroll(table, p.panel());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        tail = new Tail(scroll, table);
        JPanel top = Look.panel(p.panel());
        top.add(head, BorderLayout.NORTH);
        top.add(hidden);
        add(top, BorderLayout.NORTH);
        add(scroll);
    }

    private void requests() {
        ApiEntry a = state.engine.api(run.apiId());
        if (a != null) state.showRequests(a);
    }

    LogRun run() { return run; }

    LogEntry at(int row) { return model.at(row); }

    /** null: khong co gi de xem. */
    void show(LogRun next, Set<LogLevel> levels) {
        boolean other = next != run;
        run = next;
        List<LogEntry> lines = next == null ? List.of() : next.lines(levels);
        if (other) {
            table.clearSelection();
            model.show(lines);
            tail.restart(next != null && next.running());
        } else {
            KeepPlace.during(table, model, !tail.following(), () -> model.show(lines));
        }
        boolean scan = next != null && next.scan() != null;
        head.setVisible(scan);
        hidden.setVisible(scan && lines.isEmpty());
        if (!scan) return;
        boolean there = state.engine.api(next.apiId()) != null;
        for (FlatButton b : new FlatButton[]{open, requests}) {
            b.setEnabled(there);
            b.setToolTipText(there ? null : "This API was deleted");
        }
        title.show(List.of(new Span(next.scan().kind().label + " on " + next.api(), Palette.now().ink(), true),
                Span.soft(Text.plural(next.scan().requests(), "request") + " in " + RunText.took(next).replace("< 1 s", "under 1 s"))));
    }
}
