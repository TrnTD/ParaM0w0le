package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.net.Resp;

import java.util.List;

/** Doan xem response co di qua cache khong, dua vao header. */
public final class CacheSigns {

    private static final List<String> HEADERS = List.of("Age", "X-Cache", "Cache", "X-Cache-Hits", "X-Varnish-Cache",
            "X-Drupal-Cache", "X-Varnish", "CF-Cache-Status", "CF-RAY");

    private CacheSigns() { }

    public static boolean visible(Resp r) { return HEADERS.stream().anyMatch(h -> r.header(h) != null); }
}
