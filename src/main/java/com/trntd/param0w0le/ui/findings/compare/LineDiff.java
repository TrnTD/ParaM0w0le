package com.trntd.param0w0le.ui.findings.compare;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** So hai van ban theo dong. Chi giu cac dong khac va vai dong xung quanh. */
public final class LineDiff {

    /** mark: '-' chi co truoc, '+' chi co sau, ' ' giong nhau. */
    public record Line(char mark, String text) { }

    private static final int CONTEXT = 2;
    /** Khac nhau nhieu hon muc nay thi coi nhu hai trang khac han, bot het roi them het. */
    private static final int MAX_EDITS = 2_000;

    private LineDiff() { }

    public static List<Line> of(String before, String after) {
        List<String> a = before.lines().toList();
        List<String> b = after.lines().toList();
        int head = 0;
        while (head < a.size() && head < b.size() && a.get(head).equals(b.get(head))) head++;
        int tail = 0;
        while (tail < a.size() - head && tail < b.size() - head && a.get(a.size() - 1 - tail).equals(b.get(b.size() - 1 - tail))) tail++;
        List<Line> out = new ArrayList<>();
        for (int i = 0; i < head; i++) out.add(new Line(' ', a.get(i)));
        out.addAll(middle(a.subList(head, a.size() - tail), b.subList(head, b.size() - tail)));
        for (int i = a.size() - tail; i < a.size(); i++) out.add(new Line(' ', a.get(i)));
        return near(out);
    }

    /** Thuat toan Myers: bo nho va thoi gian theo so cho khac, khong theo do dai hai trang. */
    private static List<Line> middle(List<String> a, List<String> b) {
        Map<String, Integer> ids = new HashMap<>();
        int[] x = numbers(a, ids);
        int[] y = numbers(b, ids);
        int most = Math.min(MAX_EDITS, x.length + y.length);
        int[] far = new int[2 * most + 3];
        int zero = most + 1;
        List<int[]> steps = new ArrayList<>();
        for (int d = 0; d <= most; d++) {
            steps.add(java.util.Arrays.copyOfRange(far, zero - d - 1, zero + d + 2));
            for (int k = -d; k <= d; k += 2) {
                int i = down(far, zero, k, d) ? far[zero + k + 1] : far[zero + k - 1] + 1;
                int j = i - k;
                while (i < x.length && j < y.length && x[i] == y[j]) {
                    i++;
                    j++;
                }
                far[zero + k] = i;
                if (i >= x.length && j >= y.length) return walkBack(a, b, steps);
            }
        }
        List<Line> out = new ArrayList<>();
        a.forEach(s -> out.add(new Line('-', s)));
        b.forEach(s -> out.add(new Line('+', s)));
        return out;
    }

    private static boolean down(int[] far, int zero, int k, int d) {
        return k == -d || k != d && far[zero + k - 1] < far[zero + k + 1];
    }

    private static List<Line> walkBack(List<String> a, List<String> b, List<int[]> steps) {
        List<Line> out = new ArrayList<>();
        int i = a.size();
        int j = b.size();
        for (int d = steps.size() - 1; d >= 0; d--) {
            int[] far = steps.get(d);
            int zero = d + 1;
            int k = i - j;
            boolean down = down(far, zero, k, d);
            int from = d == 0 ? 0 : down ? far[zero + k + 1] : far[zero + k - 1];
            int start = d == 0 ? 0 : down ? from : from + 1;
            while (i > start) {
                out.add(new Line(' ', a.get(--i)));
                j--;
            }
            if (d == 0) break;
            if (down) out.add(new Line('+', b.get(--j)));
            else out.add(new Line('-', a.get(--i)));
        }
        Collections.reverse(out);
        return out;
    }

    private static int[] numbers(List<String> lines, Map<String, Integer> ids) {
        int[] out = new int[lines.size()];
        for (int i = 0; i < out.length; i++) {
            Integer id = ids.putIfAbsent(lines.get(i), ids.size());
            out[i] = id == null ? ids.size() - 1 : id;
        }
        return out;
    }

    /** Bo cac doan giong nhau o xa cho khac. */
    private static List<Line> near(List<Line> all) {
        boolean[] keep = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).mark == ' ') continue;
            for (int j = Math.max(0, i - CONTEXT); j <= Math.min(all.size() - 1, i + CONTEXT); j++) keep[j] = true;
        }
        List<Line> out = new ArrayList<>();
        boolean gap = false;
        for (int i = 0; i < all.size(); i++) {
            if (keep[i]) {
                if (gap && !out.isEmpty()) out.add(new Line(' ', "…"));
                out.add(all.get(i));
            }
            gap = !keep[i];
        }
        return out;
    }
}
