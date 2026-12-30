package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.ui.kit.Shown;
import com.trntd.param0w0le.util.Text;

/** Dong chu duoi cac o loc: dang hien bao nhieu, va vi sao co dong khong thay. */
final class LoggerNote {

    private LoggerNote() { }

    static String text(RequestLog log, boolean on, int here, int picked, boolean searching, String api) {
        int all = log.size();
        String count = Text.plural(all, "request");
        if (searching) return "Searching inside " + count + "...";
        String only = api.isEmpty() ? "" : " Only requests for " + Text.cut(Shown.text(api), 80) + ".";
        String main = all == 0 ? on ? "Logger is empty. Every request the scans send appears here." : ""
                : here == all ? count + "."
                : here == 0 ? "None of the " + count + " match these filters." + only
                : String.format("Showing %,d of %s.", here, count) + only;
        String selected = picked > 1 ? String.format(" %,d selected.", picked) : "";
        return (main + selected + full(log) + (on ? "" : " Logging is off, new requests aren't kept.")).strip();
    }

    private static String full(RequestLog log) {
        if (log.dropped() == 0) return "";
        int marked = log.droppedMarked();
        return String.format(" Logger is full, so the oldest %,d were removed. Rows with a highlight or note stay%s. Raise the limits under Settings, Logger.",
                log.dropped(), marked == 0 ? "" : String.format(" until they fill half of it, %,d of them had to go", marked));
    }
}
