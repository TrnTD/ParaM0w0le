package com.trntd.param0w0le.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cho de them the moi trong body XML: the co nhieu the con dang gia tri nhat, vi truong an hay nam canh truong that.
 * at la vi tri ngay truoc the dong, prefix la tien to namespace cua cac the con, names la ten the da co.
 */
public record XmlSpot(int at, String prefix, List<String> names) {

    private static final Pattern TOKEN = Pattern.compile("<!--.*?-->|<!\\[CDATA\\[.*?]]>|<\\?.*?\\?>|<![^>]*>"
            + "|<(/?)([A-Za-z_][\\w.:-]*+)[^>\"']*+(?:(?:\"[^\"]*+\"|'[^']*+')[^>\"']*+)*+>", Pattern.DOTALL);

    /** Mot the dang mo, va cac the con khong chua the nao khac. */
    private static final class Open {
        private final String name;
        private final List<String> leaves = new ArrayList<>();
        private boolean hasChild;

        Open(String name) { this.name = name; }
    }

    /** Null neu khong phai XML hoac XML hong. */
    public static XmlSpot of(String body) {
        if (!body.stripLeading().startsWith("<")) return null;
        Deque<Open> open = new ArrayDeque<>();
        List<String> names = new ArrayList<>();
        int at = -1;
        List<String> best = List.of();
        Matcher m = TOKEN.matcher(body);
        while (m.find()) {
            String name = m.group(2);
            if (name == null) continue;
            boolean closing = !m.group(1).isEmpty();
            boolean alone = body.charAt(m.end() - 2) == '/';
            if (!closing) {
                names.add(local(name));
                if (!open.isEmpty()) open.peek().hasChild = true;
                if (!alone) open.push(new Open(name));
                else if (!open.isEmpty()) open.peek().leaves.add(name);
                continue;
            }
            if (open.isEmpty() || !open.peek().name.equals(name)) return null;
            Open done = open.pop();
            if (!done.hasChild && !open.isEmpty()) open.peek().leaves.add(name);
            // the ngoai cung chi duoc chon khi ben trong khong co cho nao tot hon
            if (done.leaves.size() > best.size() || open.isEmpty() && at < 0) {
                at = m.start();
                best = done.leaves;
            }
        }
        if (at < 0 || !open.isEmpty()) return null;
        String first = best.isEmpty() ? "" : best.get(0);
        return new XmlSpot(at, first.substring(0, first.indexOf(':') + 1), names);
    }

    private static String local(String name) { return name.substring(name.indexOf(':') + 1); }
}
