package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.ui.log.rows.RowsModel;

/** Cac request dang hien. */
final class LoggerModel extends RowsModel<LoggedRequest> {

    LoggerModel(RequestLog log) { super(log); }

    @Override
    public int getRowCount() { return rows().size(); }

    @Override
    public int getColumnCount() { return LoggerColumn.values().length; }

    @Override
    public String getColumnName(int c) { return LoggerColumn.values()[c].label; }

    /** Tra ve ca ban ghi, bang tu chon chu de hien va cach sap xep. */
    @Override
    public Object getValueAt(int r, int c) { return at(r); }
}
