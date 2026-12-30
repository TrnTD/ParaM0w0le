package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.net.Exchange;

import java.awt.Component;
import java.awt.Font;
import java.util.List;
import java.util.function.Supplier;

/** Nhung viec giao dien nho Burp lam. Tach ra de xem thu giao dien duoc khi khong co Burp. */
public interface BurpActions {

    void toRepeater(Exchange e, String tabName);

    void toIntruder(Exchange e);

    void toOrganizer(Exchange e);

    /** Tao moi hai khung doc request va response. */
    ExchangeViewer viewer();

    /** Tao moi khung request go duoc vao. */
    RequestEditor editor();

    /** Moi request Burp da thay va co tra loi. Noi dung chi doc khi can. */
    List<Seen> siteMap();

    record Seen(String method, String origin, String path, boolean inScope, Supplier<Exchange> load) { }

    boolean dark();

    Font codeFont();

    /** Cua so cha de dat hop thoai. */
    Component window();
}
