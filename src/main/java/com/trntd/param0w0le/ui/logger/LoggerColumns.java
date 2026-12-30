package com.trntd.param0w0le.ui.logger;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.TableColumnModelEvent;
import javax.swing.event.TableColumnModelListener;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** Bat tat cot, va nho cot, do rong, cach sap xep qua lan dung lai giao dien. */
final class LoggerColumns implements TableColumnModelListener {

    private final JTable table;
    private final LoggerMemory memory;
    private final Map<LoggerColumn, TableColumn> all = new EnumMap<>(LoggerColumn.class);
    private final Map<LoggerColumn, Boolean> visible = new EnumMap<>(LoggerColumn.class);
    private boolean anyNote;

    LoggerColumns(JTable table, LoggerMemory memory) {
        this.table = table;
        this.memory = memory;
        for (LoggerColumn c : LoggerColumn.values()) {
            TableColumn t = table.getColumnModel().getColumn(c.ordinal());
            size(c, t, memory.widths.getOrDefault(c, c.width));
            all.put(c, t);
            visible.put(c, true);
        }
        table.getRowSorter().setSortKeys(memory.sort);
        table.getRowSorter().addRowSorterListener(e -> memory.sort = table.getRowSorter().getSortKeys());
        table.getColumnModel().addColumnModelListener(this);
        apply();
        table.getTableHeader().setComponentPopupMenu(headerMenu());
    }

    private static void size(LoggerColumn c, TableColumn t, int width) {
        if (!c.stretches()) {
            t.setMaxWidth(c.width * 2);
            // cot chu ngan thi khong de bi cat khi cua so hep
            if (c != LoggerColumn.SCAN && c != LoggerColumn.TYPE) t.setMinWidth(c.width - 6);
        }
        t.setPreferredWidth(width);
    }

    private boolean wanted(LoggerColumn c) {
        Boolean chosen = memory.columns.get(c);
        if (chosen != null) return chosen;
        // cot ghi chu tu hien khi co ghi chu dau tien, khong chiem cho khi chua ai dung toi
        return c == LoggerColumn.NOTE ? anyNote : c != LoggerColumn.API;
    }

    /** Goi moi nhip. */
    void notes(boolean any) {
        if (any == anyNote) return;
        anyNote = any;
        apply();
    }

    private void apply() {
        int at = 0;
        for (LoggerColumn c : LoggerColumn.values()) {
            boolean want = wanted(c);
            if (want != visible.get(c)) {
                visible.put(c, want);
                if (want) {
                    table.getColumnModel().addColumn(all.get(c));
                    table.getColumnModel().moveColumn(table.getColumnCount() - 1, at);
                } else {
                    table.getColumnModel().removeColumn(all.get(c));
                }
            }
            if (want) at++;
        }
    }

    /** Danh sach cot de bat tat. Path luon hien, thieu no thi bang khong con nghia. */
    void fill(Consumer<JMenuItem> menu) {
        for (LoggerColumn c : LoggerColumn.values()) {
            JCheckBoxMenuItem i = new JCheckBoxMenuItem(c.label, visible.get(c));
            i.setEnabled(c != LoggerColumn.URL);
            i.addActionListener(e -> {
                memory.columns.put(c, i.isSelected());
                apply();
            });
            menu.accept(i);
        }
        JMenuItem reset = new JMenuItem("Reset columns and sorting");
        reset.addActionListener(e -> reset());
        menu.accept(reset);
    }

    void fill(JMenu menu) { fill(i -> menu.add(i)); }

    private JPopupMenu headerMenu() {
        return new JPopupMenu() {
            @Override
            public void show(Component on, int x, int y) {
                removeAll();
                fill(i -> add(i));
                super.show(on, x, y);
            }
        };
    }

    private void reset() {
        memory.columns.clear();
        all.forEach((c, t) -> t.setPreferredWidth(c.width));
        table.getRowSorter().setSortKeys(null);
        apply();
        table.doLayout();
    }

    @Override
    public void columnMarginChanged(ChangeEvent e) { all.forEach((c, t) -> memory.widths.put(c, t.getPreferredWidth())); }

    @Override
    public void columnAdded(TableColumnModelEvent e) { }

    @Override
    public void columnRemoved(TableColumnModelEvent e) { }

    @Override
    public void columnMoved(TableColumnModelEvent e) { }

    @Override
    public void columnSelectionChanged(ListSelectionEvent e) { }
}
