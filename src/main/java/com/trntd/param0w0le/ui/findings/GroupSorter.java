package com.trntd.param0w0le.ui.findings;

import javax.swing.SortOrder;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntFunction;

/** Sap xep theo du lieu that cua dong, khong theo chu hien trong o. Bam lan thu ba thi ve thu tu ban dau. */
final class GroupSorter extends TableRowSorter<TableModel> {

    GroupSorter(TableModel model, IntFunction<InputGroup> rows) {
        super(model);
        setModelWrapper(new ModelWrapper<TableModel, Integer>() {
            @Override
            public TableModel getModel() { return model; }

            @Override
            public int getColumnCount() { return model.getColumnCount(); }

            @Override
            public int getRowCount() { return model.getRowCount(); }

            @Override
            public Object getValueAt(int row, int column) { return rows.apply(row); }

            @Override
            public Integer getIdentifier(int row) { return row; }
        });
        for (FindingColumn c : FindingColumn.values()) setComparator(c.ordinal(), (Comparator<?>) c.order);
        setMaxSortKeys(1);
    }

    @Override
    public void toggleSortOrder(int column) {
        List<? extends SortKey> now = getSortKeys();
        boolean back = !now.isEmpty() && now.get(0).getColumn() == column && now.get(0).getSortOrder() == SortOrder.DESCENDING;
        if (back) setSortKeys(List.of()); else super.toggleSortOrder(column);
    }
}
