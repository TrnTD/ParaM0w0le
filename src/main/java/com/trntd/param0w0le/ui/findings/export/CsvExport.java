package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;

import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Moi ket qua mot dong. */
final class CsvExport {

    private static final String HEADER = "severity,name,input,api,url,scan,title,summary,highlight,note,false positive\r\n";
    /** Khong co dau nay thi Excel doc sai chu co dau trong ghi chu. */
    private static final char UTF8_SIGN = '\ufeff';

    private CsvExport() { }

    static void write(Writer to, List<Finding> all, ScanEngine engine) throws IOException {
        to.append(UTF8_SIGN).append(HEADER);
        for (Finding f : all) {
            to.append(Stream.of(f.severity().label, f.name(), f.input(), f.api(), Facts.url(engine, f), f.kind().label, f.title(), f.summary(),
                    f.tag().mark() == Mark.NONE ? "" : f.tag().mark().label, f.tag().note(), f.falsePositive() ? "yes" : "no")
                    .map(CsvExport::cell).collect(Collectors.joining(",", "", "\r\n")));
        }
    }

    /** Ten input do may chu dat ra, nen chan truong hop Excel hieu nham la cong thuc. */
    static String cell(String s) {
        String t = !s.isEmpty() && "=+-@\t\r\n".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
        return t.matches("(?s).*[\",\r\n].*") ? "\"" + t.replace("\"", "\"\"") + "\"" : t;
    }
}
