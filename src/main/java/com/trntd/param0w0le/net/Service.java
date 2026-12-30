package com.trntd.param0w0le.net;

/** Dia chi may chu nhan request. */
public record Service(String host, int port, boolean secure) {

    public String origin() {
        boolean usual = port == (secure ? 443 : 80);
        return (secure ? "https://" : "http://") + host + (usual ? "" : ":" + port);
    }
}
