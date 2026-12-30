package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.settings.Options;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Sinh them cac cach viet khac cua ten header: co x- hoac khong, dau _ thay dau -, viet hoa chu dau. */
final class HeaderVariants {

    private HeaderVariants() { }

    static List<String> expand(List<String> names, Options o) {
        Set<String> out = new LinkedHashSet<>();
        for (String n : names) {
            if (n.isEmpty() || Character.isDigit(n.charAt(0))) continue;
            String name = o.on("lowercase headers") ? n.toLowerCase(Locale.ROOT) : n;
            add(name, o, out);
            if (o.on("try -_ bypass") && name.contains("-")) add(name.replace('-', '_'), o, out);
        }
        return new ArrayList<>(out);
    }

    private static void add(String name, Options o, Set<String> out) {
        boolean pascal = o.on("include Hyphenated-Pascal-Case headers");
        String low = name.toLowerCase(Locale.ROOT);
        String other = low.startsWith("x-") || low.startsWith("x_") ? name.substring(2) : "x-" + name;
        for (String n : List.of(name, other)) {
            if (n.isEmpty()) continue;
            out.add(n);
            if (pascal) out.add(pascal(n));
        }
    }

    /** Khong viet hoa chu ngay sau dau %, vi %s, %h la cho dien gia tri. */
    static String pascal(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            boolean start = i == 0 || !Character.isLetterOrDigit(s.charAt(i - 1)) && s.charAt(i - 1) != '%';
            b.append(start ? Character.toUpperCase(s.charAt(i)) : s.charAt(i));
        }
        return b.toString();
    }
}
