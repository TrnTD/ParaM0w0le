package com.trntd.param0w0le.net;

/** Cong gui request ra ngoai. Trong Burp dung Montoya, trong test dung socket. */
public interface Transport {

    /** Khong nem loi: khi hong hoac cho qua waitMillis thi tra ve Resp.none(). waitMillis = 0: khong tu gioi han. */
    Exchange send(Req req, boolean forceHttp1, long waitMillis);

    default Exchange send(Req req, boolean forceHttp1) { return send(req, forceHttp1, 0); }

    /** Gui hai request cung luc de so thoi gian. */
    Exchange[] sendTogether(Req first, Req second);
}
