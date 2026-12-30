package com.trntd.param0w0le.scan.guess.send;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.guess.InputType;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.settings.Options;

import java.util.List;

/** Dat mot nhom ten vao request goc. Moi loai input mot cach dat. */
public interface NameSender {

    Req build(List<String> names);

    /** Tra ve request co gia tri dung bang "value" cho mot ten. */
    default Req buildWithValue(String name, String value) { return build(List.of(Marker.nameOf(name) + "~" + value)); }

    static NameSender create(InputType type, Req base, Marker marker, Options o) {
        return switch (type) {
            case QUERY -> new QueryNames(base, marker);
            case FORM -> new FormNames(base, marker);
            case COOKIE -> new CookieNames(base, marker);
            case JSON -> new JsonNames(base, marker, o.on("auto-nest params"));
            case XML -> new XmlNames(base, marker);
            case MULTIPART -> new MultipartNames(base, marker);
            case HEADER -> TunnelNames.fits(base) ? new TunnelNames(base, marker) : new HeaderNames(base, marker);
        };
    }
}
