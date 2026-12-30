package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.ListSelectionModel;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Danh sach buoc cua mot lan scan. Bam vao chu gach chan, hoac bam dup vao dong bat ky, de mo thu ma dong do noi toi. */
final class LogTable extends FlatTable {

    private static final int TEXT = 2;

    private final LogModel model;
    private final Predicate<LogEntry> link;

    LogTable(LogModel model, Predicate<LogEntry> link, Consumer<LogEntry> open) {
        super(model);
        this.model = model;
        this.link = link;
        setBackground(Palette.now().panel());
        setTableHeader(null);
        setRowHeight(rowHeight(this));
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        setDefaultRenderer(Object.class, new LogCell(model, link));
        fixed(0, "00:00:00", 28);
        fixed(1, "Warning", 2 * LogCell.PAD + 8);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                // giu Ctrl hoac Shift la dang chon nhieu dong
                if (row < 0 || e.getButton() != MouseEvent.BUTTON1 || e.isControlDown() || e.isShiftDown()) return;
                if (onLink(e.getPoint()) || e.getClickCount() == 2) open.accept(model.at(row));
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                setCursor(onLink(e.getPoint()) ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : null);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    static int rowHeight(FlatTable t) { return t.getFontMetrics(Look.font()).getHeight() + 7; }

    /** Cot rong vua du cho chu nay, khong co gian. */
    private void fixed(int column, String longest, int more) {
        int w = getFontMetrics(Look.font()).stringWidth(longest) + more;
        getColumnModel().getColumn(column).setMinWidth(w);
        getColumnModel().getColumn(column).setMaxWidth(w);
    }

    /** Chi phan co chu moi la cho bam, khoang trong ben phai de danh cho viec chon dong. */
    private boolean onLink(Point p) {
        int row = rowAtPoint(p);
        if (row < 0 || columnAtPoint(p) != TEXT || !link.test(model.at(row))) return false;
        return p.x - getCellRect(row, TEXT, true).x <= LogCell.PAD + getFontMetrics(getFont()).stringWidth(model.at(row).text());
    }

    List<LogEntry> picked() { return Arrays.stream(getSelectedRows()).mapToObj(model::at).toList(); }
}
