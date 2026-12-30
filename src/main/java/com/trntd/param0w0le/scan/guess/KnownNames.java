package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.settings.Options;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Ten khong can thu: da co san trong request, qua quen thuoc, nguoi dung bao bo, hoac da bao roi. */
final class KnownNames {

    private final Set<String> names = new HashSet<>();
    /** Ten nguoi dung bao bo qua o lan scan nay. */
    private final Set<String> skip = new HashSet<>();
    private final Options o;
    private final Memory memory;
    private final InputType type;

    KnownNames(Req base, Options o, Memory memory, InputType type) {
        this.o = o;
        this.memory = memory;
        this.type = type;
        switch (type) {
            case COOKIE -> names.addAll(List.of("__cfduid", "PHPSESSID", "csrftoken"));
            case QUERY -> names.add("lang");
            case HEADER -> {
                if (o.on("skip boring words")) names.addAll(Wordlists.set(Wordlists.BORING));
            }
            default -> { }
        }
        names.addAll(KeyExtractor.names(base, type));
        for (String s : OwnNames.skipped(o)) skip.add(fold(s));
    }

    boolean contains(String entry) {
        String name = Marker.nameOf(entry);
        return names.contains(entry) || names.contains(name)
                || name.contains("_") && names.contains(name.replace('_', '-'))
                || skips(name)
                || o.on("only report unique params") && memory.reported(name);
    }

    /** Header con duoc thu them kieu X_Foo, bo X-Foo thi bo ca kieu do. */
    boolean skips(String name) {
        String n = fold(name);
        return skip.contains(n) || type == InputType.HEADER && skip.contains(n.replace('_', '-'));
    }

    /** Header khong phan biet chu hoa, cac loai khac thi co. */
    String fold(String name) { return type == InputType.HEADER ? name.toLowerCase(Locale.ROOT) : name; }

    void add(String entry) {
        names.add(entry);
        names.add(Marker.nameOf(entry));
        memory.remember(Marker.nameOf(entry));
    }
}
