package com.trntd.param0w0le.ui.apis;

import javax.swing.AbstractListModel;
import javax.swing.DefaultListSelectionModel;
import javax.swing.JList;
import javax.swing.ListSelectionModel;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Danh sach thay duoc noi dung ma van giu cac dong dang chon va cho dang cuon. */
final class KeptList<T> extends JList<T> {

    private final Rows<T> rows;
    private boolean quiet;

    KeptList() {
        super(new Rows<>());
        rows = (Rows<T>) getModel();
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
    }

    List<T> shown() { return rows.all; }

    /** Dang tu doi lua chon, khong phai nguoi dung bam. */
    boolean quiet() { return quiet; }

    /** Dong nguoi dung vua bam cuoi cung trong nhung dong dang chon, null neu khong chon gi. */
    T lead() {
        int i = getLeadSelectionIndex();
        return i >= 0 && i < rows.all.size() && isSelectedIndex(i) ? rows.all.get(i) : getSelectedValue();
    }

    /** Nguoi dung dang giu chuot chon do thi chua doi gi, lan ve ke tiep sau khi tha se doi. */
    void replace(List<T> next) {
        if (getValueIsAdjusting() || next.equals(rows.all)) return;
        List<T> keep = getSelectedValuesList();
        T lead = lead();
        T anchor = at(getAnchorSelectionIndex());
        Map<T, Integer> where = new IdentityHashMap<>();
        for (int i = 0; i < next.size(); i++) where.put(next.get(i), i);
        quiet = true;
        ListSelectionModel s = getSelectionModel();
        s.setValueIsAdjusting(true);
        s.clearSelection();
        rows.all = List.copyOf(next);
        rows.changed();
        for (T t : keep) if (where.containsKey(t)) s.addSelectionInterval(where.get(t), where.get(t));
        if (anchor != null && where.containsKey(anchor) && isSelectedIndex(where.get(anchor))) s.addSelectionInterval(where.get(anchor), where.get(anchor));
        if (s instanceof DefaultListSelectionModel d && lead != null && where.containsKey(lead)) d.moveLeadSelectionIndex(where.get(lead));
        s.setValueIsAdjusting(false);
        quiet = false;
    }

    private T at(int i) { return i >= 0 && i < rows.all.size() ? rows.all.get(i) : null; }

    /** Chon dung mot dong va cuon toi, khong bao cho ai. Khong bao gio de len dong nguoi dung dang bam. */
    void pick(T t) {
        if (getValueIsAdjusting()) return;
        int i = rows.all.indexOf(t);
        if (i < 0 || isSelectedIndex(i)) return;
        quiet = true;
        setSelectedIndex(i);
        ensureIndexIsVisible(i);
        quiet = false;
    }

    /** Chon het nhung van giu dong dang mo. */
    void selectAll() {
        if (rows.all.isEmpty()) return;
        int lead = isSelectedIndex(getLeadSelectionIndex()) ? getLeadSelectionIndex() : 0;
        ListSelectionModel s = getSelectionModel();
        s.setValueIsAdjusting(true);
        s.setSelectionInterval(0, rows.all.size() - 1);
        if (s instanceof DefaultListSelectionModel d) d.moveLeadSelectionIndex(lead);
        s.setValueIsAdjusting(false);
    }

    /** Dong con lai gan nhat sau khi vai dong bi xoa: uu tien dong ngay duoi, roi toi dong ngay tren. */
    static <T> T neighbour(List<T> before, T gone, Predicate<T> alive) {
        int at = before.indexOf(gone);
        for (int i = at + 1; at >= 0 && i < before.size(); i++) if (alive.test(before.get(i))) return before.get(i);
        for (int i = at - 1; i >= 0; i--) if (alive.test(before.get(i))) return before.get(i);
        return null;
    }

    private static final class Rows<T> extends AbstractListModel<T> {

        private List<T> all = List.of();

        @Override
        public int getSize() { return all == null ? 0 : all.size(); }

        @Override
        public T getElementAt(int i) { return all.get(i); }

        void changed() { fireContentsChanged(this, 0, Math.max(0, all.size() - 1)); }
    }
}
