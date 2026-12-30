package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.log.RunsModel.Row;

import javax.swing.ListSelectionModel;
import javax.swing.table.TableColumn;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Bang cac lan scan. Bam mot dong de xem tung buoc, bam dup de mo API hoac thu tim thay. */
final class RunsTable extends FlatTable {

    /** Viec cua khung log khi nguoi dung bam vao mot dong. */
    interface Clicked {
        void row(Row r);

        void open(Row r);
    }

    private final RunsModel model;
    private final Predicate<LogEntry> link;
    /** Dong dang hien cac buoc du khong ai chon no, thuong la lan scan moi nhat. */
    private LogRun current;
    private boolean thin;

    RunsTable(RunsModel model, Predicate<LogEntry> link, Predicate<LogRun> paused, Clicked clicked) {
        super(model);
        this.model = model;
        this.link = link;
        setBackground(Palette.now().panel());
        getTableHeader().setBackground(Palette.now().panel());
        getTableHeader().setDefaultRenderer(RunsCell.head());
        setRowHeight(LogTable.rowHeight(this));
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        setDefaultRenderer(Object.class, new RunsCell(model, link, paused, this::current, () -> thin));
        narrow(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                if (row < 0 || e.getButton() != MouseEvent.BUTTON1 || e.isControlDown() || e.isShiftDown()) return;
                if (onLink(e.getPoint()) || e.getClickCount() == 2) clicked.open(model.at(row)); else clicked.row(model.at(row));
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                setCursor(onLink(e.getPoint()) ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : null);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    LogRun current() { return getSelectedRowCount() > 0 ? null : current; }

    void current(LogRun r) {
        if (current == r) return;
        current = r;
        repaint();
    }

    /** Khung qua hep thi bo cot Scan, ten scan chuyen sang dung dau cau trong cot ke ben. */
    void narrow(boolean on) {
        if (on == thin && getColumnModel().getColumn(0).getMinWidth() > 20) return;
        thin = on;
        int time = getFontMetrics(Look.font()).stringWidth("00:00:00");
        size(RunsModel.TIME, time + 28, time + 28, time + 28);
        size(RunsModel.API, 90, on ? 170 : 200, 5_000);
        size(RunsModel.SCAN, on ? 0 : 90, on ? 0 : 185, on ? 0 : 230);
        size(RunsModel.WHAT, 120, on ? 380 : 420, 5_000);
        size(RunsModel.REQUESTS, 74, 74, 84);
        size(RunsModel.TOOK, 66, 66, 78);
    }

    private void size(int column, int least, int wanted, int most) {
        TableColumn c = getColumnModel().getColumn(column);
        c.setMinWidth(0);
        c.setMaxWidth(most);
        c.setMinWidth(least);
        c.setPreferredWidth(wanted);
    }

    private boolean onLink(Point p) {
        int row = rowAtPoint(p);
        if (row < 0 || columnAtPoint(p) != RunsModel.WHAT) return false;
        LogEntry step = model.at(row).step();
        return step != null && link.test(step)
                && p.x - getCellRect(row, RunsModel.WHAT, true).x <= RunsCell.PAD + getFontMetrics(getFont()).stringWidth(step.text());
    }

    List<Row> picked() { return Arrays.stream(getSelectedRows()).mapToObj(model::at).toList(); }
}
