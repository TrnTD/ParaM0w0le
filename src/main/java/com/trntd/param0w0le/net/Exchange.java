package com.trntd.param0w0le.net;

/** Mot request da gui va tra loi cua no. raw la ban goc cua Burp, null neu khong co. */
public record Exchange(Req req, Resp resp, Raw raw) {

    public Exchange(Req req, Resp resp) { this(req, resp, null); }

    /** Ban de giu lau trong Logger. */
    public Raw keep() { return raw == null ? new Raw.InMemory(this) : raw.keep(); }
}
