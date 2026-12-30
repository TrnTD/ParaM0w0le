package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.scan.guess.WordList.Word;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Bang cac ten se thu. Ten bi bo qua van nam nguyen cho, chi mo di, de con dua lai duoc. */
final class WordsTable extends FlatTable {

    private final Model model;

    WordsTable() { this(new Model()); }

    private WordsTable(Model model) {
        super(model);
        this.model = model;
        widths(330, 170, 100);
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
    }

    List<Word> rows() { return model.rows; }

    List<Word> picked() { return Arrays.stream(getSelectedRows()).mapToObj(model.rows::get).toList(); }

    /** Giu lua chon theo ten khi danh sach doi. */
    void show(List<Word> next) {
        Set<String> keep = new HashSet<>();
        for (Word w : picked()) keep.add(w.name());
        model.rows = next;
        model.fireTableDataChanged();
        if (keep.isEmpty()) return;
        getSelectionModel().setValueIsAdjusting(true);
        for (int i = 0; i < next.size(); i++) if (keep.contains(next.get(i).name())) addRowSelectionInterval(i, i);
        getSelectionModel().setValueIsAdjusting(false);
    }

    private static final class Model extends AbstractTableModel {

        private static final String[] NAMES = {"Name", "Comes from", ""};

        private List<Word> rows = List.of();

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return NAMES.length; }

        @Override
        public String getColumnName(int c) { return NAMES[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            Word w = rows.get(r);
            if (c == 0) return new Cell(w.name(), w.skipped() ? Palette.now().soft() : null, Look.code());
            if (c == 1) return Cell.soft(w.from());
            return w.skipped() ? new Cell("Skipped", null, Look.bold(0)) : Cell.soft("");
        }
    }
}
