package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Rand;

/** Tinh gia tri gui kem moi ten. Ten co dang "ten~gia tri" thi dung gia tri do. */
public final class Marker {

    private static final String FUZZ = "<a`'\"${{\\";
    private static final String CALLBACK_DOMAIN = "oastify.com";

    private final Options options;
    private final String host;
    /** Hai ky tu rieng cua lan scan nay, de khong nham voi gia tri luu tu lan scan khac. */
    private final String tag = Rand.text(2);

    public Marker(Options options, String host) {
        this.options = options;
        this.host = host;
    }

    public static String nameOf(String entry) {
        int t = entry.indexOf('~');
        return t < 0 ? entry : entry.substring(0, t);
    }

    /** Phan co dinh cua gia tri, dung de tim lai trong response sau nay. */
    public String fingerprint(String entry) { return options.text("canary") + Rand.hash(nameOf(entry)) + tag; }

    private String generated(String entry) {
        String forced = options.text("force canary");
        if (!forced.isEmpty()) return forced;
        return fingerprint(entry) + Rand.text(5) + (options.on("fuzz detect") ? FUZZ : "");
    }

    public String value(String entry) {
        int t = entry.indexOf('~');
        if (t < 0) return generated(entry);
        return flip(entry.substring(t + 1)
                .replace("%s", generated(entry))
                .replace("%h", host)
                .replace("%c", CALLBACK_DOMAIN)
                .replace("%r", Rand.token()));
    }

    /** Dao nguoc cac gia tri bat/tat de thay duoc khac biet. */
    static String flip(String v) {
        return switch (v) {
            case "true" -> "false";
            case "false" -> "true";
            case "1" -> "0";
            case "0" -> "1";
            default -> v;
        };
    }

    static boolean flippable(String v) { return !flip(v).equals(v); }
}
