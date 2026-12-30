package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ByteArray;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.utilities.CompressionType;
import burp.api.montoya.utilities.CompressionUtils;
import com.trntd.param0w0le.net.Resp;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Giai nen body, vi so sanh va tim chuoi tren du lieu nen thi khong co nghia. */
final class Unpacker {

    private final CompressionUtils utils;

    Unpacker(CompressionUtils utils) { this.utils = utils; }

    /** Ban de engine doc va so sanh. */
    Resp read(HttpResponse r, double millis) {
        Resp raw = Resp.parse(r.toByteArray().getBytes(), millis);
        ByteArray plain = plain(raw);
        return plain == null ? raw : raw.withBody(new String(plain.getBytes(), StandardCharsets.ISO_8859_1));
    }

    /** Ban de hien trong khung cua Burp, giai nen giong Repeater. */
    HttpResponse readable(HttpResponse r) {
        ByteArray plain = plain(Resp.parse(r.toByteArray().getBytes(), 0));
        return plain == null ? r : r.withRemovedHeader("Content-Encoding").withBody(plain);
    }

    /** Body da giai nen, null neu khong nen hoac khong giai duoc. */
    private ByteArray plain(Resp raw) {
        String encoding = raw.header("Content-Encoding");
        if (encoding == null || raw.body().isEmpty()) return null;
        CompressionType type = switch (encoding.trim().toLowerCase(Locale.ROOT)) {
            case "gzip", "x-gzip" -> CompressionType.GZIP;
            case "deflate" -> CompressionType.DEFLATE;
            case "br" -> CompressionType.BROTLI;
            default -> null;
        };
        if (type == null) return null;
        try {
            return utils.decompress(ByteArray.byteArray(raw.body().getBytes(StandardCharsets.ISO_8859_1)), type);
        } catch (RuntimeException e) {
            // Burp da giai nen san, hoac may chu khai sai kieu nen
            return null;
        }
    }
}
