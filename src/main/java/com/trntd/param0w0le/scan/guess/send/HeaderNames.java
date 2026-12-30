package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.Marker;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

record HeaderNames(Req base, Marker marker) implements NameSender {

    @Override
    public Req build(List<String> names) {
        Set<String> sent = new HashSet<>();
        names.forEach(n -> sent.add(Marker.nameOf(n).toLowerCase(Locale.ROOT)));
        List<String> lines = new ArrayList<>();
        for (String line : base.headerLines()) {
            int colon = line.indexOf(':');
            String name = colon < 0 ? line : line.substring(0, colon);
            // header trung ten thi doi ten cai cu, tranh gui hai header giong nhau
            lines.add(sent.contains(name.toLowerCase(Locale.ROOT)) ? "old" + line : line);
        }
        for (String n : names) lines.add(Marker.nameOf(n) + ": " + marker.value(n));
        return base.withLines(lines);
    }
}
