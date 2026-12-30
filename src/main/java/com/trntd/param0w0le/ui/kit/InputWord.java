package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.util.Text;

/** Ten ngan cua cho trong request ma ket qua nam o do: Header, Query, Body, Cookie. */
public final class InputWord {

    private InputWord() { }

    public static String of(Finding f) {
        return switch (f.input()) {
            case "query param" -> "Query";
            case "body param", "JSON field", "XML element" -> "Body";
            case "header", "header mutation", "Host header" -> "Header";
            default -> Text.capital(f.input());
        };
    }

    /** Ten day du, vi du "JSON field in the body". */
    public static String full(Finding f) {
        return switch (f.input()) {
            case "query param" -> "Query param in the URL";
            case "body param" -> "Param in the body";
            case "JSON field", "XML element" -> f.input() + " in the body";
            case "header" -> "Request header";
            default -> Text.capital(f.input());
        };
    }
}
