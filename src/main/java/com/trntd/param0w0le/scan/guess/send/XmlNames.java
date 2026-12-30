package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.util.XmlSpot;

import java.util.List;

/** Them moi ten thanh mot the con, giu nguyen phan XML con lai. */
final class XmlNames implements NameSender {

    private final Req base;
    private final Marker marker;
    private final XmlSpot spot;

    XmlNames(Req base, Marker marker) {
        this.base = base;
        this.marker = marker;
        this.spot = XmlSpot.of(base.body());
    }

    @Override
    public Req build(List<String> names) {
        StringBuilder more = new StringBuilder();
        for (String entry : names) {
            String tag = spot.prefix() + Marker.nameOf(entry);
            more.append('<').append(tag).append('>').append(escape(marker.value(entry))).append("</").append(tag).append('>');
        }
        String body = base.body();
        return base.withBody(body.substring(0, spot.at()) + more + body.substring(spot.at()));
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
}
