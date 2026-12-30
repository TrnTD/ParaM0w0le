package com.trntd.param0w0le.ui.log.rows;

import javax.swing.DefaultListSelectionModel;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Giu nguyen cac dong dang chon va cho dang doc khi bang them, bot hoac loc lai. */
public final class KeepPlace {

    private record Seen(int id, int offset) { }

    private KeepPlace() { }

    /** holdScroll = false khi bang dang chay theo dong moi nhat. */
    public static void during(JTable t, Placed m, boolean holdScroll, Runnable change) {
        int[] picked = Arrays.stream(t.getSelectedRows()).map(r -> idAt(t, m, r)).toArray();
        ListSelectionModel s = t.getSelectionModel();
        // nguoi dung dang giu chuot chon do: doi du lieu xong phai tra lai dung trang thai do, khong thi luc tha khong ai biet
        boolean held = s.getValueIsAdjusting();
        int leadId = idOr(t, m, s.getLeadSelectionIndex());
        int anchorId = idOr(t, m, s.getAnchorSelectionIndex());
        List<Seen> seen = holdScroll ? visible(t, m) : List.of();
        change.run();
        int[] left = Arrays.stream(picked).filter(id -> m.indexOf(id) >= 0).toArray();
        if (held) hold(t, m, left, leadId, anchorId);
        // JTable tu giu duoc khi chi them bot vai doan, chi mat khi bang doi het. Truoc do chua chon gi thi de nguyen dong ma change vua chon
        else if (picked.length > 0 && left.length != t.getSelectedRowCount()) pick(t, m, left, leadId);
        for (Seen old : seen) {
            int row = viewRow(t, m, old.id());
            if (row < 0) continue;
            scroll(t, Math.max(0, t.getCellRect(row, 0, true).y + old.offset()));
            return;
        }
    }

    private static int idOr(JTable t, Placed m, int row) { return row >= 0 && row < t.getRowCount() ? idAt(t, m, row) : -1; }

    private static int idAt(JTable t, Placed m, int row) { return m.idAt(t.convertRowIndexToModel(row)); }

    /** Vi tri tren man hinh cua dong co id nay, am neu khong hien. */
    public static int viewRow(JTable t, Placed m, int id) {
        int at = m.indexOf(id);
        return at < 0 ? -1 : t.convertRowIndexToView(at);
    }

    /** Chon dung cac dong nay. Dong lead la dong ma phim mui ten se di tiep tu do. */
    public static void pick(JTable t, Placed m, int[] ids, int leadId) {
        ListSelectionModel s = t.getSelectionModel();
        select(t, m, ids);
        int lead = viewRow(t, m, leadId);
        if (lead >= 0 && s.isSelectedIndex(lead)) s.addSelectionInterval(lead, lead);
        s.setValueIsAdjusting(false);
    }

    /** Nhu pick() nhung de lan chon van con do, con giu ca dong bat dau keo. */
    private static void hold(JTable t, Placed m, int[] ids, int leadId, int anchorId) {
        select(t, m, ids);
        if (!(t.getSelectionModel() instanceof DefaultListSelectionModel d)) return;
        int anchor = viewRow(t, m, anchorId);
        int lead = viewRow(t, m, leadId);
        if (anchor >= 0) d.setAnchorSelectionIndex(anchor);
        if (lead >= 0) d.moveLeadSelectionIndex(lead);
    }

    private static void select(JTable t, Placed m, int[] ids) {
        int[] rows = Arrays.stream(ids).map(id -> viewRow(t, m, id)).filter(r -> r >= 0).sorted().toArray();
        ListSelectionModel s = t.getSelectionModel();
        s.setValueIsAdjusting(true);
        s.clearSelection();
        for (int i = 0; i < rows.length; i++) {
            int from = i;
            while (i + 1 < rows.length && rows[i + 1] == rows[i] + 1) i++;
            s.addSelectionInterval(rows[from], rows[i]);
        }
    }

    private static List<Seen> visible(JTable t, Placed m) {
        List<Seen> out = new ArrayList<>();
        Rectangle view = t.getVisibleRect();
        if (view.isEmpty() || view.y == 0) return out;
        int last = t.rowAtPoint(new Point(0, view.y + view.height - 1));
        for (int r = t.rowAtPoint(new Point(0, view.y)); r >= 0 && r <= (last < 0 ? t.getRowCount() - 1 : last); r++) {
            out.add(new Seen(idAt(t, m, r), view.y - t.getCellRect(r, 0, true).y));
        }
        return out;
    }

    private static void scroll(JTable t, int y) {
        if (!(t.getParent() instanceof JViewport v) || v.getViewPosition().y == y) return;
        v.setViewPosition(new Point(v.getViewPosition().x, y));
    }
}
