package com.trntd.param0w0le.support;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.ExchangeViewer;
import com.trntd.param0w0le.ui.findings.MessageText;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Shown;

import java.awt.Component;

/** Thay cho khung cua Burp khi chup man hinh, vi khung that chi co trong Burp. */
final class TextViewer implements ExchangeViewer {

    private final MessageText request = new MessageText();
    private final MessageText response = new MessageText();
    private final Component left = Look.scroll(request, Palette.now().raise());
    private final Component right = Look.scroll(response, Palette.now().raise());

    @Override
    public Component request() { return left; }

    @Override
    public Component response() { return right; }

    @Override
    public void show(Exchange e, String inRequest, String inResponse) {
        request.show(e == null ? "" : Shown.text(e.req().text()), inRequest);
        response.show(e == null ? "" : Shown.text(e.resp().text()), inResponse);
    }
}
