package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.net.Exchange;

import java.awt.Component;

/** Khung request go duoc vao. Trong Burp la khung cua chinh Burp, nhu o Repeater. */
public interface RequestEditor {

    Component view();

    /** Mo request goc. typed: ban dang sua do tu truoc, null neu chua sua gi. */
    void show(Exchange original, byte[] typed);

    /** Request dang nam trong khung, null neu van y nhu ban goc. */
    byte[] typed();
}
