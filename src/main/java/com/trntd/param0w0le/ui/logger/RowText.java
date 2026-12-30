package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.kit.Shown;

import java.util.List;
import java.util.stream.Collectors;

/** Mot dong cua Logger duoi dang chu, cho viec chep va luu CSV. */
final class RowText {

    static final String CSV_HEAD = "id,time,scan,api,method,url,status,length,type,milliseconds,highlight,note";

    private RowText() { }

    private static List<String> fields(LoggedRequest r) {
        boolean ok = r.status() != 0;
        return List.of(String.valueOf(r.id()), LoggerColumn.TIMES.format(r.time()), r.kind().label, Shown.text(r.api()), r.method(),
                Shown.text(r.url()), ok ? String.valueOf(r.status()) : "", ok ? String.valueOf(r.length()) : "", r.type(),
                ok ? String.valueOf(Math.round(r.millis())) : "", r.tag().mark() == Mark.NONE ? "" : r.tag().mark().label, r.tag().note());
    }

    /** Cach nhau bang tab, de dan thang vao bang tinh. */
    static String tabbed(LoggedRequest r) {
        return fields(r).stream().map(s -> s.replaceAll("[\\t\\r\\n]+", " ")).collect(Collectors.joining("\t"));
    }

    static String csv(LoggedRequest r) { return fields(r).stream().map(RowText::cell).collect(Collectors.joining(",")); }

    /** Duong dan va ten do may chu hoac scan dat ra, nen chan truong hop Excel hieu nham la cong thuc. */
    private static String cell(String s) {
        String t = !s.isEmpty() && "=+-@\t".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
        return t.matches("(?s).*[\",\r\n].*") ? "\"" + t.replace("\"", "\"\"") + "\"" : t;
    }
}
