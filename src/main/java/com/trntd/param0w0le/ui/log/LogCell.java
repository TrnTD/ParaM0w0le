package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.util.Map;
import java.util.function.Predicate;

/** Ve mot o cua danh sach buoc, mau theo muc do. Dong mo duoc thi gach chan. */
final class LogCell extends DefaultTableCellRenderer {

    static final int PAD = 5;

    private final LogModel model;
    private final Predicate<LogEntry> link;
    private final Font plain = Look.font();
    private final Font underlined = underlined(plain);

    LogCell(LogModel model, Predicate<LogEntry> link) {
        this.model = model;
        this.link = link;
        putClientProperty("html.disable", Boolean.TRUE);
    }

    static Font underlined(Font f) { return f.deriveFont(Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON)); }

    /** Dong Info va Debug chi to mau o cot muc do, chu de mau thuong cho de doc. */
    static Color ink(LogEntry e) {
        boolean loud = e.level() == LogLevel.FOUND || e.level() == LogLevel.WARNING || e.level() == LogLevel.ERROR;
        return loud ? LevelTone.of(e.level()).strong() : e.level() == LogLevel.DEBUG ? Palette.now().soft() : Palette.now().ink();
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
        super.getTableCellRendererComponent(t, v, sel, false, row, col);
        Palette p = Palette.now();
        LogEntry e = model.at(row);
        boolean opens = col == 2 && link.test(e);
        setForeground(col == 0 ? p.soft() : col == 1 ? LevelTone.of(e.level()).strong() : ink(e));
        setFont(opens ? underlined : plain);
        setBackground(sel ? p.wash() : p.panel());
        setBorder(Look.pad(0, col == 0 ? 16 : PAD, 0, PAD));
        setToolTipText(opens ? "Click to open: " + e.text() : e.text());
        return this;
    }
}
