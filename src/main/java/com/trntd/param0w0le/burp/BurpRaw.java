package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Raw;
import com.trntd.param0w0le.net.Resp;

/** Giu nguyen doi tuong cua Burp. */
record BurpRaw(HttpRequestResponse message, Unpacker unpacker, double millis) implements Raw {

    @Override
    public Exchange read() {
        Resp resp = message.hasResponse() ? unpacker.read(message.response(), millis) : Resp.none();
        return new Exchange(Messages.req(message.request()), resp, this);
    }

    @Override
    public byte[] responseBytes() { return message.hasResponse() ? message.response().toByteArray().getBytes() : new byte[0]; }

    @Override
    public Raw keep() {
        try {
            return new BurpRaw(message.copyToTempFile(), unpacker, millis);
        } catch (RuntimeException e) {
            // khong ghi duoc ra dia thi danh giu trong bo nho
            return this;
        }
    }
}
