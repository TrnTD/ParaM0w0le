package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.Marker;

import java.util.List;

record FormNames(Req base, Marker marker) implements NameSender {

    @Override
    public Req build(List<String> names) {
        String more = Pairs.join(names, marker, "&");
        Req r = base.withBody(base.body().isEmpty() ? more : base.body() + "&" + more);
        return r.header("Content-Type") == null ? r.withHeader("Content-Type", "application/x-www-form-urlencoded") : r;
    }
}
