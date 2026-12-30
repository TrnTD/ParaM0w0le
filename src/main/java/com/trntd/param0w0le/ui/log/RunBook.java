package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.JournalReader;
import com.trntd.param0w0le.log.LogEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Doc nhat ky tung nhip va gom cac dong cua cung mot lan scan lai voi nhau. */
final class RunBook {

    private final JournalReader<LogEntry> reader;
    private final List<LogRun> runs = new ArrayList<>();
    private final Map<Integer, LogRun> byScan = new HashMap<>();

    RunBook(EventLog log) { reader = new JournalReader<>(log); }

    /** Xep theo luc bat dau. */
    List<LogRun> runs() { return Collections.unmodifiableList(runs); }

    /** False neu nhat ky khong doi. */
    boolean pull() {
        JournalReader.News<LogEntry> n = reader.next();
        if (n.lost()) drop();
        boolean sorted = true;
        for (LogEntry e : n.fresh()) {
            LogRun r = e.run() == null ? null : byScan.get(e.run().id());
            if (r != null) {
                r.add(e);
                continue;
            }
            r = new LogRun(e);
            if (e.run() != null) byScan.put(e.run().id(), r);
            sorted &= runs.isEmpty() || runs.get(runs.size() - 1).key() < r.key();
            runs.add(r);
        }
        // dong duoc hoan tac quay ve dung cho cu
        if (!sorted) runs.sort(Comparator.comparingInt(LogRun::key));
        return n.lost() || !n.fresh().isEmpty();
    }

    private void drop() {
        runs.forEach(r -> r.keep(reader::knows));
        runs.removeIf(r -> r.lines().isEmpty());
        byScan.values().removeIf(r -> r.lines().isEmpty());
    }
}
