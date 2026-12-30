package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Dong chu tren bang: dang hien bao nhieu, va vi sao co ket qua khong thay. */
final class FindingsLine {

    private FindingsLine() { }

    /** open: ket qua dang mo o duoi, co the null. */
    static String text(List<Finding> all, FindingFilter f, FindingTable table, Finding open) {
        if (all.isEmpty()) return "Nothing found yet. Finds appear here while the scan runs.";
        int rows = table.getRowCount();
        if (rows == 0 && !f.active()) return "Every find is marked as false positive. Press Show false positives to see them.";
        String more = hidden(all, f) + (open != null && f.active() && !f.matches(open) ? " The filters hide the find shown below." : "");
        if (rows == 0) return "No find matches these filters." + more;
        int chosen = table.getSelectedRowCount();
        if (chosen > 1) return Text.plural(chosen, "input") + " selected, " + Text.plural(table.pickedFinds().size(), "find") + " in total." + more;
        if (!f.active()) return Text.plural(rows, "input") + "." + more;
        return "Showing " + rows + " of " + Text.plural(all.stream().map(Finding::groupKey).distinct().count(), "input") + "." + more;
    }

    private static String hidden(List<Finding> all, FindingFilter f) {
        long n = f.wrong() ? 0 : all.stream().filter(x -> x.falsePositive() && f.matches(x)).count();
        return n == 0 ? "" : " " + Text.plural(n, "false positive") + (n == 1 ? " is" : " are") + " hidden.";
    }
}
