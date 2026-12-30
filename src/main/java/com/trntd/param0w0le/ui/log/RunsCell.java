package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.log.RunsModel.Row;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Ve mot o cua bang cac lan scan. Chi cot "What happened" co mau. */
final class RunsCell extends DefaultTableCellRenderer {

    static final int PAD = 7;
    /** Cac buoc nam duoi dong cua lan scan thi thut vao. */
    private static final int INDENT = 14;

    private final RunsModel model;
    private final Predicate<LogEntry> link;
    private final Predicate<LogRun> paused;
    private final Supplier<LogRun> current;
    private final BooleanSupplier thin;
    private final Font plain = Look.font();
    private final Font bold = Look.bold(0);
    private final Font underlined = LogCell.underlined(plain);

    RunsCell(RunsModel model, Predicate<LogEntry> link, Predicate<LogRun> paused, Supplier<LogRun> current, BooleanSupplier thin) {
        this.model = model;
        this.link = link;
        this.paused = paused;
        this.current = current;
        this.thin = thin;
        putClientProperty("html.disable", Boolean.TRUE);
    }

    private static boolean right(int col) { return col == RunsModel.REQUESTS || col == RunsModel.TOOK; }

    static TableCellRenderer head() {
        return (t, v, sel, focus, row, col) -> {
            JLabel l = Look.soft(String.valueOf(v));
            l.setOpaque(true);
            l.setBackground(Palette.now().panel());
            l.setHorizontalAlignment(right(col) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            l.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(2, col == 0 ? 14 : PAD, 3, col == RunsModel.TOOK ? 12 : PAD)));
            return l;
        };
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
        Row r = model.at(row);
        super.getTableCellRendererComponent(t, v, sel, false, row, col);
        Palette p = Palette.now();
        setHorizontalAlignment(right(col) ? RIGHT : LEFT);
        boolean lit = sel || r.step() == null && r.run() == current.get();
        setBackground(lit ? p.wash() : p.panel());
        int left = col > 0 ? PAD : r.step() == null ? 11 : 11 + INDENT;
        setBorder(col > 0 ? Look.pad(0, left, 0, col == RunsModel.TOOK ? 12 : PAD)
                : BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, lit ? p.accent() : p.panel()), Look.pad(0, left, 0, 0)));
        if (r.step() != null) step(r.step(), col); else run(r.run(), col);
        String text = getText();
        setToolTipText(text.isEmpty() ? null : text);
        return this;
    }

    private void step(LogEntry e, int col) {
        setFont(col == RunsModel.WHAT && link.test(e) ? underlined : plain);
        setForeground(col == RunsModel.API ? LevelTone.of(e.level()).strong() : col == RunsModel.WHAT ? LogCell.ink(e) : Palette.now().soft());
    }

    private void run(LogRun r, int col) {
        Palette p = Palette.now();
        setFont(plain);
        setForeground(col == RunsModel.SCAN || col == RunsModel.API && r.scan() != null ? p.ink() : p.soft());
        if (col != RunsModel.WHAT) return;
        RunText what = RunText.of(r, paused.test(r));
        setText(thin.getAsBoolean() && r.scan() != null ? r.scan().kind().label + ": " + what.text() : what.text());
        setFont(what.bold() ? bold : plain);
        setForeground(what.tone() == null ? p.soft() : what.tone() == Tone.PLAIN ? p.ink() : what.tone().strong());
    }
}
