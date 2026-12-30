package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.scan.guess.KeyPath;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.util.Text;

import java.util.List;
import java.util.stream.Collectors;

/** Viet cac ten thanh dang ten=gia tri. */
final class Pairs {

    private Pairs() { }

    static String join(List<String> names, Marker marker, String separator) {
        return names.stream()
                .map(n -> Text.encodeParam(KeyPath.bracketed(Marker.nameOf(n))) + "=" + Text.encodeParam(marker.value(n)))
                .collect(Collectors.joining(separator));
    }
}
