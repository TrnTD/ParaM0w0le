package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.ui.log.rows.KeyedModel;

/** Moi dong la mot lan scan. Khung hep thi cac buoc cua lan scan dang mo nam ngay duoi dong do. */
final class RunsModel extends KeyedModel<RunsModel.Row> {

    static final int TIME = 0;
    static final int API = 1;
    static final int SCAN = 2;
    static final int WHAT = 3;
    static final int REQUESTS = 4;
    static final int TOOK = 5;

    private static final String[] NAMES = {"Time", "API", "Scan", "What happened", "Requests", "Took"};

    /** step khac null: day la mot buoc cua run, khong phai dong cua ca lan scan. */
    record Row(LogRun run, LogEntry step) { }

    @Override
    protected int key(Row r) { return r.step == null ? r.run.key() * 2 : r.step.id() * 2 + 1; }

    @Override
    public int getColumnCount() { return NAMES.length; }

    @Override
    public String getColumnName(int c) { return NAMES[c]; }

    @Override
    public Object getValueAt(int r, int c) {
        Row row = at(r);
        if (row.step != null) {
            return switch (c) {
                case TIME -> LogText.TIME.format(row.step.time());
                case API -> row.step.level().label;
                case WHAT -> row.step.text();
                default -> "";
            };
        }
        return switch (c) {
            case TIME -> LogText.TIME.format(row.run.lines().get(0).time());
            case API -> row.run.api();
            case SCAN -> row.run.scan() == null ? "" : row.run.scan().kind().label;
            case WHAT -> RunText.of(row.run, false).text();
            case REQUESTS -> RunText.requests(row.run);
            default -> RunText.took(row.run);
        };
    }
}
