package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.net.Exchange;

import java.awt.Component;

/** Hai khung doc request va response. Trong Burp la khung cua chinh Burp. */
public interface ExchangeViewer {

    Component request();

    Component response();

    /** e = null thi xoa trang. inRequest, inResponse: chu can to sang o moi ben, rong neu khong co. */
    void show(Exchange e, String inRequest, String inResponse);

    default void show(Exchange e, String highlight) { show(e, highlight, highlight); }
}
