package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.util.Json;
import com.trntd.param0w0le.util.XmlSpot;

import java.util.Locale;

/** Noi dat ten can thu trong request. */
public enum InputType {
    QUERY("query param"), HEADER("header"), COOKIE("cookie"), FORM("body param"), JSON("JSON field"), XML("XML element"), MULTIPART("body param");

    public final String label;

    InputType(String label) { this.label = label; }

    public static InputType of(ScanKind kind, Req r) {
        return switch (kind) {
            case HEADER -> HEADER;
            case COOKIE -> COOKIE;
            case BODY -> body(r);
            default -> QUERY;
        };
    }

    private static InputType body(Req r) {
        if (Json.parse(r.body()) != null) return JSON;
        if (XmlSpot.of(r.body()) != null) return XML;
        String type = r.header("Content-Type");
        return type != null && type.toLowerCase(Locale.ROOT).contains("multipart/form-data") ? MULTIPART : FORM;
    }
}
