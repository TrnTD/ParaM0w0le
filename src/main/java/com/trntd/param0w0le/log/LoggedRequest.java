package com.trntd.param0w0le.log;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Tag;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Raw;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.util.Text;

import java.time.LocalTime;

/**
 * Mot dong trong Logger. Chi giu nhung gi bang can hien, noi dung day du nam trong raw va duoc doc khi can.
 * id tang dan theo thu tu nhan duoc tra loi. status = 0 la khong co tra loi.
 * tag chi duoc doc o day, muon doi thi goi RequestLog.mark() hoac note().
 */
public record LoggedRequest(int id, LocalTime time, int apiId, String api, ScanKind kind, String method, Service service, String host,
                            String target, int status, int length, String type, double millis, long size, Raw raw, Tag tag) implements Numbered {

    /** Request do ten co the dai hang chuc nghin ky tu, dong trong bang khong can het. */
    private static final int MAX_TARGET = 2_000;

    static LoggedRequest of(int id, ApiEntry api, ScanKind kind, Exchange e, Raw raw) {
        Req q = e.req();
        Resp r = e.resp();
        // scan SSRF doi header Host nen no co the khac noi nhan ket noi
        String host = q.header("Host") == null ? q.service().host() : q.header("Host");
        return new LoggedRequest(id, LocalTime.now(), api.id(), api.label(), kind, q.method(), q.service(), host,
                Text.cut(q.target(), MAX_TARGET), r.status(), r.body().length(), r.contentType(), r.millis(), size(q, r), raw, new Tag());
    }

    /** Dia chi day du. Duong dan qua dai thi phai doc lai tu ban goc. */
    public String url() {
        if (target.length() >= MAX_TARGET) {
            try {
                return raw.read().req().url();
            } catch (RuntimeException e) {
                // Burp da don file tam, dung tam ban da cat
            }
        }
        return target.startsWith("/") ? service.origin() + target : target;
    }

    private static long size(Req q, Resp r) {
        long n = 200L + q.target().length() + q.body().length() + r.head().length() + r.body().length();
        for (String l : q.headerLines()) n += l.length();
        return n;
    }
}
