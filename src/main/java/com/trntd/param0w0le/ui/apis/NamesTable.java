package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Bang ten, chon duoc nhieu dong va giu lua chon khi danh sach dai them. */
final class NamesTable extends FlatTable {

    /** Chu trong cot ket qua. strong: to mau de de thay. */
    record Shown(String text, boolean strong) { }

    private final Model model;

    NamesTable(Function<NameRow, Shown> result) { this(new Model(result)); }

    private NamesTable(Model model) {
        super(model);
        this.model = model;
        widths(290, 110, 140);
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
    }

    List<NameRow> rows() { return model.rows; }

    List<NameRow> picked() { return Arrays.stream(getSelectedRows()).mapToObj(model.rows::get).toList(); }

    void show(List<NameRow> next) {
        if (next.equals(model.rows)) {
            repaint();
            return;
        }
        Set<String> keep = new HashSet<>();
        for (NameRow n : picked()) keep.add(n.kind().id + "|" + n.text());
        model.rows = next;
        model.fireTableDataChanged();
        if (keep.isEmpty()) return;
        getSelectionModel().setValueIsAdjusting(true);
        for (int i = 0; i < next.size(); i++) if (keep.contains(next.get(i).kind().id + "|" + next.get(i).text())) addRowSelectionInterval(i, i);
        getSelectionModel().setValueIsAdjusting(false);
    }

    private static final class Model extends AbstractTableModel {

        private static final String[] NAMES = {"Name", "Input", "Result"};

        private final Function<NameRow, Shown> result;
        private List<NameRow> rows = List.of();

        Model(Function<NameRow, Shown> result) { this.result = result; }

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return NAMES.length; }

        @Override
        public String getColumnName(int c) { return NAMES[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            NameRow n = rows.get(r);
            if (c == 0) return new Cell(n.shown(), null, Look.code());
            if (c == 1) return Cell.soft(n.kind().label);
            Shown s = result.apply(n);
            return s.strong() ? new Cell(s.text(), Palette.now().accent(), Look.bold(0)) : Cell.soft(s.text());
        }
    }
}
