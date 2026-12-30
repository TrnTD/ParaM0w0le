package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.Marker;

import java.util.List;

record CookieNames(Req base, Marker marker) implements NameSender {

    @Override
    public Req build(List<String> names) {
        String old = base.header("Cookie");
        String more = Pairs.join(names, marker, "; ");
        return base.withHeader("Cookie", old == null || old.isBlank() ? more : old.replaceFirst(";\\s*$", "") + "; " + more);
    }
}
