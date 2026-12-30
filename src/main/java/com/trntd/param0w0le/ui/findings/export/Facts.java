package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;

import java.nio.charset.StandardCharsets;

/** Nhung thu can suy ra tu mot ket qua. */
public final class Facts {

    private Facts() { }

    /** Request dai dien cho ket qua: bang chung dau tien, khong co thi request binh thuong. Co the null. */
    public static Exchange main(Finding f) { return f.evidence().isEmpty() ? f.normal() : f.evidence().get(0).exchange(); }

    public static String url(ScanEngine engine, Finding f) {
        ApiEntry a = engine.api(f.apiId());
        if (a != null) return a.req().url();
        return main(f) == null ? "" : main(f).req().url();
    }

    /** Chuoi trong engine la 1 ky tu 1 byte, doi ve UTF-8 de doc duoc. */
    public static String utf8(String raw) { return new String(raw.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8); }
}
