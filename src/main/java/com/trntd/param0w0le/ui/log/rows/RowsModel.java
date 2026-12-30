package com.trntd.param0w0le.ui.log.rows;

import com.trntd.param0w0le.log.Journal;
import com.trntd.param0w0le.log.JournalReader;
import com.trntd.param0w0le.log.Numbered;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Cac dong dang hien cua mot nhat ky, xep theo id. Moi nhip chi doc phan thay doi, khong loc lai tu dau. */
public abstract class RowsModel<T extends Numbered> extends AbstractTableModel implements Placed {

    /** Bo nhieu doan roi rac thi bao doi het mot lan re hon bao tung doan. */
    private static final int MAX_GAPS = 8;

    private final JournalReader<T> reader;
    private List<T> rows = new ArrayList<>();

    protected RowsModel(Journal<T> log) { this.reader = new JournalReader<>(log); }

    public T at(int row) { return rows.get(row); }

    public List<T> rows() { return Collections.unmodifiableList(rows); }

    @Override
    public int idAt(int row) { return at(row).id(); }

    @Override
    public int indexOf(int id) {
        int lo = 0;
        int hi = rows.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int at = rows.get(mid).id();
            if (at == id) return mid;
            if (at < id) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1;
    }

    /** Dong nay da duoc doc va van con trong nhat ky, du co the dang bi loc di. */
    public boolean knows(T row) { return reader.knows(row); }

    /** Bo cac dong khong con, tra ve nhung dong chua doc. Noi goi loc roi dua lai qua add(). */
    public List<T> pull() {
        JournalReader.News<T> n = reader.next();
        if (n.lost()) drop();
        return n.fresh();
    }

    private void drop() {
        List<int[]> gaps = new ArrayList<>();
        for (int i = 0; i < rows.size() && gaps.size() <= MAX_GAPS; i++) {
            if (reader.knows(rows.get(i))) continue;
            int from = i;
            while (i + 1 < rows.size() && !reader.knows(rows.get(i + 1))) i++;
            gaps.add(new int[]{from, i});
        }
        if (gaps.size() > MAX_GAPS) {
            rows.removeIf(r -> !reader.knows(r));
            fireTableDataChanged();
            return;
        }
        for (int[] g : gaps.reversed()) {
            rows.subList(g[0], g[1] + 1).clear();
            fireTableRowsDeleted(g[0], g[1]);
        }
    }

    /** more xep theo id. Dong da bi bo trong luc cho loc thi khong them nua. */
    public void add(List<T> more) {
        List<T> good = more.stream().filter(r -> reader.knows(r) && indexOf(r.id()) < 0).toList();
        if (good.isEmpty()) return;
        int from = rows.size();
        if (from == 0 || rows.get(from - 1).id() < good.get(0).id()) {
            rows.addAll(good);
            fireTableRowsInserted(from, rows.size() - 1);
            return;
        }
        rows = merge(rows, good);
        fireTableDataChanged();
    }

    private static <T extends Numbered> List<T> merge(List<T> a, List<T> b) {
        List<T> out = new ArrayList<>(a.size() + b.size());
        int j = 0;
        for (T r : a) {
            while (j < b.size() && b.get(j).id() < r.id()) out.add(b.get(j++));
            out.add(r);
        }
        out.addAll(b.subList(j, b.size()));
        return out;
    }

    /** Lan pull() sau doc lai tu dau, dung khi doi dieu kien loc. */
    public void reset() {
        rows.clear();
        reader.reset();
        fireTableDataChanged();
    }
}
