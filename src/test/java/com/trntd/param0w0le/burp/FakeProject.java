package com.trntd.param0w0le.burp;

import burp.api.montoya.persistence.PersistedObject;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** File project gia, chi giu ba kieu du lieu ma extension dung. */
final class FakeProject {

    final Map<Object, Object> strings = new ConcurrentHashMap<>();
    final Map<Object, Object> messages = new ConcurrentHashMap<>();
    final Map<Object, Object> numbers = new ConcurrentHashMap<>();
    final AtomicInteger messageWrites = new AtomicInteger();

    PersistedObject data() {
        return Stub.of(PersistedObject.class)
                .on("getString", a -> strings.get(a[0])).on("setString", a -> strings.put(a[0], a[1])).on("deleteString", a -> strings.remove(a[0]))
                .on("stringKeys", a -> Set.copyOf(strings.keySet()))
                .on("getHttpRequestResponse", a -> messages.get(a[0])).on("setHttpRequestResponse", a -> {
                    messageWrites.incrementAndGet();
                    return messages.put(a[0], a[1]);
                })
                .on("deleteHttpRequestResponse", a -> messages.remove(a[0])).on("httpRequestResponseKeys", a -> Set.copyOf(messages.keySet()))
                .on("getInteger", a -> numbers.get(a[0])).on("setInteger", a -> numbers.put(a[0], a[1])).on("deleteInteger", a -> numbers.remove(a[0]))
                .make();
    }
}
