package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.persistence.PersistedObject;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.save.Vault;

import java.util.HashSet;
import java.util.Set;

/** Cat du lieu vao phan cua extension trong file project. Ban tin duoc luu nguyen doi tuong cua Burp. */
final class ProjectVault implements Vault {

    private final PersistedObject data;
    private final Unpacker unpacker;

    ProjectVault(PersistedObject data, Unpacker unpacker) {
        this.data = data;
        this.unpacker = unpacker;
    }

    @Override
    public Set<String> keys() {
        Set<String> out = new HashSet<>(data.stringKeys());
        out.addAll(data.httpRequestResponseKeys());
        return out;
    }

    @Override
    public String text(String key) { return data.getString(key); }

    @Override
    public void text(String key, String value) { data.setString(key, value); }

    @Override
    public Exchange exchange(String key) {
        HttpRequestResponse x = data.getHttpRequestResponse(key);
        Integer micros = data.getInteger(key);
        return x == null ? null : new BurpRaw(x, unpacker, micros == null ? 0 : micros / 1000.0).read();
    }

    @Override
    public void exchange(String key, Exchange e) {
        data.setHttpRequestResponse(key, Messages.toBurp(e));
        data.setInteger(key, (int) Math.min(Integer.MAX_VALUE, e.resp().millis() * 1000));
    }

    @Override
    public void delete(String key) {
        data.deleteString(key);
        data.deleteHttpRequestResponse(key);
        data.deleteInteger(key);
    }
}
