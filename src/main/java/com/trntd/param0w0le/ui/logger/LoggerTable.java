package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.log.rows.KeepPlace;

import javax.swing.ListSelectionModel;
import javax.swing.table.TableRowSorter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** Bang request. Bam ten cot de sap xep, bam chuot phai vao ten cot de bat tat cot. */
final class LoggerTable extends FlatTable {

    private final LoggerModel model;

    LoggerTable(LoggerModel model) {
        super(model);
        this.model = model;
        TableRowSorter<LoggerModel> sorter = new TableRowSorter<>(model);
        for (LoggerColumn c : LoggerColumn.values()) sorter.setComparator(c.ordinal(), c.order);
        setRowSorter(sorter);
        setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        setRowHeight(getRowHeight() - 5);
    }

    @Override
    public Object getValueAt(int row, int column) { return LoggerColumn.values()[convertColumnIndexToModel(column)].cell.apply(rowAt(row)); }

    @Override
    protected Mark markOf(int row) { return rowAt(row).tag().mark(); }

    private LoggedRequest rowAt(int row) { return model.at(convertRowIndexToModel(row)); }

    /** Dong con tro dang dung, la dong hien o khung duoi. */
    LoggedRequest picked() {
        int lead = getSelectionModel().getLeadSelectionIndex();
        int r = lead >= 0 && lead < getRowCount() && isRowSelected(lead) ? lead : getSelectedRow();
        return r < 0 ? null : rowAt(r);
    }

    /** Moi dong dang chon, theo thu tu nhin thay. */
    List<LoggedRequest> pickedAll() { return Arrays.stream(getSelectedRows()).mapToObj(this::rowAt).toList(); }

    /** Moi dong dang hien, theo thu tu nhin thay. */
    List<LoggedRequest> shown() { return IntStream.range(0, getRowCount()).mapToObj(this::rowAt).toList(); }

    /** Chon cac dong nay neu con trong bang, va cuon toi dong dau. */
    void pick(List<LoggedRequest> rows) {
        if (rows.isEmpty()) return;
        KeepPlace.pick(this, model, rows.stream().mapToInt(LoggedRequest::id).toArray(), rows.get(0).id());
        if (getSelectedRow() >= 0) scrollRectToVisible(getCellRect(getSelectedRow(), 0, true));
    }

    /** Dang bi giu chuot thi dung yen, khong thi dong duoi con tro troi di. */
    void toNewest() {
        if (getRowCount() == 0 || getSelectionModel().getValueIsAdjusting()) return;
        int row = convertRowIndexToView(model.getRowCount() - 1);
        scrollRectToVisible(getCellRect(row, 0, true));
    }
}
