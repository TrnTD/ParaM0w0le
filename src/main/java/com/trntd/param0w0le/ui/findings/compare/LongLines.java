package com.trntd.param0w0le.ui.findings.compare;

/**
 * JSON va HTML nen thanh mot dong thi so theo dong khong thay duoc gi. Cat dong dai sau dau phay va ngoac,
 * tuc la theo noi dung, nen cho khac o dau khong lam lech cac doan sau.
 */
final class LongLines {

    private static final int LONG = 300;
    /** Khi da cat thi cat ca dong vua, de dong 290 va dong 310 chu khong bi coi la khac het. */
    private static final int SHORT = 80;
    /** Doan khong co cho cat, vi du base64, van phai cat de khung chu khong cham. */
    private static final int MAX_PIECE = 2_000;

    private LongLines() { }

    static boolean any(String text) { return text.lines().anyMatch(l -> l.length() > LONG); }

    static String split(String text) {
        StringBuilder sb = new StringBuilder(text.length() + text.length() / 16);
        text.lines().forEach(l -> {
            if (l.length() <= SHORT) sb.append(l).append('\n');
            else cut(l, sb);
        });
        return sb.toString();
    }

    private static void cut(String line, StringBuilder out) {
        int from = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            char next = i + 1 < line.length() ? line.charAt(i + 1) : ' ';
            boolean end = c == ',' || c == '{' || c == '}' && next != ',' || c == '>' && next == '<' || i - from + 1 >= MAX_PIECE;
            if (!end) continue;
            out.append(line, from, i + 1).append('\n');
            from = i + 1;
        }
        if (from < line.length()) out.append(line, from, line.length()).append('\n');
    }
}
