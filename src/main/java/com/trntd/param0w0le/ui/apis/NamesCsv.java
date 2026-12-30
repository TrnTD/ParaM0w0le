package com.trntd.param0w0le.ui.apis;

import java.util.List;
import java.util.function.Function;

/** Danh sach ten da thu, dang CSV. */
final class NamesCsv {

    private NamesCsv() { }

    static String text(String api, List<NameRow> rows, Function<NameRow, String> result) {
        StringBuilder sb = new StringBuilder("name,input,result,api\r\n");
        for (NameRow n : rows) {
            sb.append(cell(n.text())).append(',').append(cell(n.kind().label)).append(',').append(cell(result.apply(n))).append(',').append(cell(api)).append("\r\n");
        }
        return sb.toString();
    }

    /** Ten co the lay tu may chu, nen chan truong hop Excel hieu nham la cong thuc. */
    private static String cell(String s) {
        String t = !s.isEmpty() && "=+-@\t".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
        return t.matches("(?s).*[\",\r\n].*") ? "\"" + t.replace("\"", "\"\"") + "\"" : t;
    }
}
