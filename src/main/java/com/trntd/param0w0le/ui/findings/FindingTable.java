package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.kit.FlatTable;

import javax.swing.JComponent;
import javax.swing.JToolTip;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/** Bang ket qua. Giu dong dang chon va cho dang cuon khi du lieu doi. */
final class FindingTable extends FlatTable {

    private static final class Model extends AbstractTableModel {

        private List<InputGroup> rows = List.of();

        @Override
        public int getRowCount() { return rows.size(); }

        @Override
        public int getColumnCount() { return FindingColumn.values().length; }

        @Override
        public String getColumnName(int c) { return FindingColumn.values()[c].title; }

        @Override
        public Object getValueAt(int r, int c) { return FindingColumn.values()[c].cell(rows.get(r)); }
    }

    private final Model model;
    private boolean quiet;
    private int place;

    FindingTable(Runnable onPick) {
        super(new Model());
        model = (Model) getModel();
        widths(Arrays.stream(FindingColumn.values()).mapToInt(c -> c.width).toArray());
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        setRowSorter(new GroupSorter(model, r -> model.rows.get(r)));
        getSelectionModel().addListSelectionListener(e -> { if (!quiet && !e.getValueIsAdjusting() && getSelectedRow() >= 0) onPick.run(); });
    }

    /** Nguoi dung dang giu chuot chon do. Doi dong hay doi lua chon luc nay la cuop mat lan bam cua ho. */
    boolean held() { return getSelectionModel().getValueIsAdjusting(); }

    InputGroup at(int viewRow) { return model.rows.get(convertRowIndexToModel(viewRow)); }

    int rowOf(String key) {
        for (int i = 0; i < getRowCount(); i++) if (at(i).key().equals(key)) return i;
        return -1;
    }

    /** Dong nguoi dung vua dung toi. */
    InputGroup lead() {
        int r = getSelectionModel().getLeadSelectionIndex();
        return r >= 0 && r < getRowCount() && isRowSelected(r) ? at(r) : getSelectedRow() < 0 ? null : at(getSelectedRow());
    }

    List<InputGroup> picked() { return Arrays.stream(getSelectedRows()).mapToObj(this::at).toList(); }

    List<Finding> pickedFinds() { return picked().stream().flatMap(g -> g.all().stream()).toList(); }

    /** Moi ket qua dang hien, theo thu tu dang sap xep. */
    List<Finding> shownFinds() {
        return IntStream.range(0, getRowCount()).mapToObj(this::at).flatMap(g -> g.all().stream()).toList();
    }

    /** Cho cua dong dang chon truoc lan doi du lieu gan nhat, de chon dong ke tiep khi dong do bi xoa. */
    int place() { return Math.clamp(place, 0, Math.max(0, getRowCount() - 1)); }

    void pick(int row, boolean scroll) {
        quiet = true;
        setRowSelectionInterval(row, row);
        quiet = false;
        if (scroll) scrollRectToVisible(getCellRect(row, 0, true));
    }

    void pickNothing() {
        quiet = true;
        clearSelection();
        quiet = false;
    }

    void rows(List<InputGroup> next) {
        Set<String> chosen = new HashSet<>(picked().stream().map(InputGroup::key).toList());
        InputGroup lead = lead();
        Rectangle seen = getVisibleRect();
        // neo vao dong dang chon neu nhin thay no, khong thi vao dong tren cung
        int anchor = lead != null && seen.intersects(getCellRect(rowOf(lead.key()), 0, true)) ? rowOf(lead.key()) : rowAtPoint(new Point(0, seen.y));
        String anchorKey = seen.y > 0 && anchor >= 0 ? at(anchor).key() : null;
        int offset = anchorKey == null ? 0 : getCellRect(anchor, 0, true).y - seen.y;
        if (getSelectedRow() >= 0) place = getSelectedRow();
        quiet = true;
        model.rows = next;
        model.fireTableDataChanged();
        ListSelectionModel s = getSelectionModel();
        s.setValueIsAdjusting(true);
        int leadRow = -1;
        for (int i = 0; i < getRowCount() && !chosen.isEmpty(); i++) {
            if (!chosen.contains(at(i).key())) continue;
            s.addSelectionInterval(i, i);
            if (lead != null && lead.key().equals(at(i).key())) leadRow = i;
        }
        // chon lai dong chinh sau cung de Shift+mui ten di tiep tu dung cho
        if (leadRow >= 0) s.addSelectionInterval(leadRow, leadRow);
        s.setValueIsAdjusting(false);
        quiet = false;
        int now = anchorKey == null ? -1 : rowOf(anchorKey);
        if (now >= 0 && getParent() instanceof JViewport v) {
            int max = Math.max(0, getPreferredSize().height - v.getExtentSize().height);
            v.setViewPosition(new Point(v.getViewPosition().x, Math.clamp(getCellRect(now, 0, true).y - offset, 0, max)));
        }
    }

    @Override
    protected Mark markOf(int row) { return at(row).mark(); }

    /** Ten input do may chu dat, khong de chu thich hieu "<html>" la HTML va tai anh tu ngoai. */
    @Override
    public JToolTip createToolTip() {
        JToolTip t = super.createToolTip();
        t.putClientProperty("html.disable", Boolean.TRUE);
        return t;
    }

    @Override
    public Component prepareRenderer(TableCellRenderer r, int row, int column) {
        Component c = super.prepareRenderer(r, row, column);
        String note = at(row).note();
        if (!note.isEmpty() && convertColumnIndexToModel(column) == FindingColumn.NOTE.ordinal() && c instanceof JComponent j) j.setToolTipText(note);
        return c;
    }
}
