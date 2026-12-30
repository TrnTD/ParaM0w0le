package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.settings.Options;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Ten nguoi dung tu them hoac bao bo qua, luu thanh mot dong chu, cach nhau bang dau cach hoac dau phay. */
public final class OwnNames {

    public static final String ADD = "names to add";
    public static final String SKIP = "names to skip";
    /** Khoa JSON co the co dau cach, ma dau cach la cho ngan giua hai ten. */
    private static final String SPACE = "%20";
    private static final String COMMA = "%2C";

    private OwnNames() { }

    public static Set<String> added(Options o) { return of(o.text("names to add")); }

    public static Set<String> skipped(Options o) { return of(o.text("names to skip")); }

    private static Set<String> of(String text) {
        Set<String> out = new LinkedHashSet<>();
        for (String s : text.split("[\\s,]+")) {
            String name = s.replace(SPACE, " ").replace(COMMA, ",");
            if (!name.isBlank()) out.add(name);
        }
        return out;
    }

    public static String text(Collection<String> names) {
        return names.stream().map(n -> n.replace(" ", SPACE).replace(",", COMMA)).distinct().collect(Collectors.joining(" "));
    }
}
