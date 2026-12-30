package com.trntd.param0w0le.ui.findings.export;

/** Viet chu tu may chu vao Markdown ma khong pha vo dinh dang xung quanh. */
final class Markdown {

    private Markdown() { }

    static String plain(String s) { return s.replaceAll("\\R", " ").replaceAll("([\\\\`*\\[\\]<>|])", "\\\\$1"); }

    /** Rao phai dai hon day dau ` dai nhat ben trong. */
    static String code(String s) {
        String t = s.replaceAll("\\R", " ");
        String fence = "`".repeat(longest(t) + 1);
        String space = t.startsWith("`") || t.endsWith("`") ? " " : "";
        return fence + space + t + space + fence;
    }

    static String block(String kind, String s) {
        String fence = "`".repeat(Math.max(3, longest(s) + 1));
        return fence + kind + "\n" + s + (s.endsWith("\n") ? "" : "\n") + fence + "\n";
    }

    private static int longest(String s) {
        int best = 0;
        int run = 0;
        for (int i = 0; i < s.length(); i++) {
            run = s.charAt(i) == '`' ? run + 1 : 0;
            best = Math.max(best, run);
        }
        return best;
    }
}
