package com.trntd.param0w0le.save;

import com.trntd.param0w0le.net.Exchange;

import java.util.Set;

/** Cho cat du lieu trong file project cua Burp. */
public interface Vault {

    Set<String> keys();

    /** Null neu khong co. */
    String text(String key);

    void text(String key, String value);

    /** Null neu khong co. */
    Exchange exchange(String key);

    void exchange(String key, Exchange e);

    /** Xoa ca chu lan ban tin mang khoa nay. */
    void delete(String key);
}
