package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.net.Req;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** Chu de chep ra ngoai. */
final class Clip {

    private Clip() { }

    static void put(String text) { Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null); }

    static String urls(List<ApiEntry> apis) { return apis.stream().map(a -> a.req().url()).distinct().collect(Collectors.joining("\n")); }

    static String requests(List<ApiEntry> apis) { return apis.stream().map(a -> request(a.req())).collect(Collectors.joining("\r\n\r\n")); }

    /** Engine giu moi byte mot ky tu, chep ra thi phai doc lai theo UTF-8. */
    static String request(Req r) { return new String(r.bytes(), StandardCharsets.UTF_8); }
}
