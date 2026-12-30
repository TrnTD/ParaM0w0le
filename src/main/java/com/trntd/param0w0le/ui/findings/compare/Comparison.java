package com.trntd.param0w0le.ui.findings.compare;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.ui.findings.compare.LineDiff.Line;
import com.trntd.param0w0le.ui.kit.Shown;

import java.util.ArrayList;
import java.util.List;

/** Response cua mot bang chung khac response binh thuong o dau. changes: dong dau cua tung cho khac. */
public record Comparison(List<Line> lines, List<Integer> changes, boolean split, boolean cut) {

    /** Khung chu cham dan khi qua nhieu dong. */
    private static final int MAX_LINES = 3_000;

    /** Co the mat vai chuc ms voi trang lon, nen goi ngoai luong giao dien. */
    public static Comparison of(Exchange normal, Exchange other) {
        String a = Shown.text(normal.resp().text());
        String b = Shown.text(other.resp().text());
        boolean split = LongLines.any(a) || LongLines.any(b);
        List<Line> all = split ? LineDiff.of(LongLines.split(a), LongLines.split(b)) : LineDiff.of(a, b);
        List<Line> kept = all.size() > MAX_LINES ? List.copyOf(all.subList(0, MAX_LINES)) : all;
        List<Integer> starts = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) {
            if (kept.get(i).mark() != ' ' && (i == 0 || kept.get(i - 1).mark() == ' ')) starts.add(i);
        }
        return new Comparison(kept, starts, split, all.size() > MAX_LINES);
    }

    /** Trang nho thi tinh ngay, khoi phai nhay chu "Comparing". */
    public static boolean quick(Exchange a, Exchange b) { return a.resp().body().length() + b.resp().body().length() < 20_000; }

    public static String facts(Resp r) {
        return r.ok() ? String.format("%d, %,d bytes, %,d ms", r.status(), r.body().length(), Math.round(r.millis())) : "no answer";
    }
}
