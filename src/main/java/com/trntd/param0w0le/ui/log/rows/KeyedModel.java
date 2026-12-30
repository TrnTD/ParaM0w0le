package com.trntd.param0w0le.ui.log.rows;

import javax.swing.table.AbstractTableModel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bang nhan ca danh sach moi moi lan. Chi them o cuoi thi bao dung phan them, de lua chon va cho cuon khong bi mat. */
public abstract class KeyedModel<R> extends AbstractTableModel implements Placed {

    private List<R> rows = List.of();
    private Map<Integer, Integer> places;

    protected abstract int key(R row);

    public final List<R> rows() { return rows; }

    public final R at(int row) { return rows.get(row); }

    @Override
    public final int getRowCount() { return rows.size(); }

    @Override
    public final int idAt(int row) { return key(rows.get(row)); }

    @Override
    public final int indexOf(int id) {
        if (places == null) {
            places = new HashMap<>();
            for (int i = 0; i < rows.size(); i++) places.put(key(rows.get(i)), i);
        }
        return places.getOrDefault(id, -1);
    }

    /** False neu khong co gi doi. */
    public final boolean show(List<R> next) {
        int old = rows.size();
        boolean longer = next.size() >= old && next.subList(0, old).equals(rows);
        if (longer && next.size() == old) return false;
        rows = List.copyOf(next);
        places = null;
        if (longer) fireTableRowsInserted(old, next.size() - 1); else fireTableDataChanged();
        return true;
    }
}
