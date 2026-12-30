package com.trntd.param0w0le.ui.apis;

import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.List;

/** Cat mot duong dan dai thanh nhieu dong vua be rong, uu tien cat sau dau /, ?, & va dau cham. */
final class PathLines {

    /** Phan truoc dau ? va phan tu dau ? tro di, vi hai phan ve hai mau. */
    record Part(String path, String query) { }

    private PathLines() { }

    /** most: qua so dong nay thi dong cuoi ket thuc bang dau ba cham. */
    static List<Part> of(String target, FontMetrics m, int width, int most) {
        int query = target.indexOf('?') < 0 ? target.length() : target.indexOf('?');
        List<Part> out = new ArrayList<>();
        int from = 0;
        while (from < target.length() && out.size() < most) {
            int to = end(target, from, m, width);
            boolean cut = out.size() == most - 1 && to < target.length();
            String text = target.substring(from, to);
            int split = Math.clamp(query - from, 0, text.length());
            String tail = text.substring(split);
            out.add(cut ? new Part(text.substring(0, split), tail + "…") : new Part(text.substring(0, split), tail));
            from = to;
        }
        return out.isEmpty() ? List.of(new Part(target, "")) : out;
    }

    private static int end(String s, int from, FontMetrics m, int width) {
        int w = 0;
        int nice = -1;
        for (int i = from; i < s.length(); i++) {
            w += m.charWidth(s.charAt(i));
            if (w > width && i > from) return nice > from + (i - from) / 2 ? nice : i;
            if ("/?&.".indexOf(s.charAt(i)) >= 0) nice = i + 1;
        }
        return s.length();
    }
}
