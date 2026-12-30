package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.editor.EditorOptions;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.ExchangeViewer;

import java.awt.Component;

/** Khung request va response cua chinh Burp: Pretty, Raw, Hex, Render, tim kiem va menu chuot phai deu co san. */
final class BurpViewer implements ExchangeViewer {

    private final Unpacker unpacker;
    private final HttpRequestEditor request;
    private final HttpResponseEditor response;

    BurpViewer(UserInterface ui, Unpacker unpacker) {
        this.unpacker = unpacker;
        request = ui.createHttpRequestEditor(EditorOptions.READ_ONLY);
        response = ui.createHttpResponseEditor(EditorOptions.READ_ONLY);
    }

    @Override
    public Component request() { return request.uiComponent(); }

    @Override
    public Component response() { return response.uiComponent(); }

    @Override
    public void show(Exchange e, String inRequest, String inResponse) {
        if (e == null) {
            request.setRequest(HttpRequest.httpRequest());
            response.setResponse(HttpResponse.httpResponse());
            return;
        }
        HttpRequestResponse x = Messages.toBurp(e);
        request.setRequest(x.request());
        response.setResponse(x.hasResponse() ? unpacker.readable(x.response()) : HttpResponse.httpResponse());
        request.setSearchExpression(inRequest);
        response.setSearchExpression(inResponse);
    }
}
