package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.ui.log.rows.KeyedModel;

/** Tung buoc cua lan scan dang mo. */
final class LogModel extends KeyedModel<LogEntry> {

    @Override
    protected int key(LogEntry e) { return e.id(); }

    @Override
    public int getColumnCount() { return 3; }

    @Override
    public Object getValueAt(int r, int c) {
        LogEntry e = at(r);
        return switch (c) {
            case 0 -> LogText.TIME.format(e.time());
            case 1 -> e.level().label;
            default -> e.text();
        };
    }
}
