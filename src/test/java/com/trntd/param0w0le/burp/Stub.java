package com.trntd.param0w0le.burp;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** Dung mot interface bat ky cua Burp. Ham nao khong khai bao thi tra ve gia tri rong hop kieu. */
final class Stub<T> implements InvocationHandler {

    private final Class<T> type;
    private final Map<String, Function<Object[], Object>> answers = new HashMap<>();
    private final Map<Method, Object> children = new HashMap<>();

    private Stub(Class<T> type) { this.type = type; }

    static <T> Stub<T> of(Class<T> type) { return new Stub<>(type); }

    Stub<T> on(String method, Function<Object[], Object> answer) {
        answers.put(method, answer);
        return this;
    }

    Stub<T> give(String method, Object value) { return on(method, a -> value); }

    T make() { return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, this)); }

    @Override
    public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
        Function<Object[], Object> f = answers.get(m.getName());
        Class<?> r = m.getReturnType();
        if (f != null) {
            Object v = f.apply(args == null ? new Object[0] : args);
            // ham dang ky chi can ghi lai tham so, gia tri tra ve khong quan trong
            return v != null && !r.isPrimitive() && !r.isInstance(v) ? null : v;
        }
        switch (m.getName()) {
            case "equals": return proxy == args[0];
            case "hashCode": return System.identityHashCode(this);
            case "toString": return type.getSimpleName();
            default:
        }
        if (m.isDefault()) return InvocationHandler.invokeDefault(proxy, m, args);
        if (r == boolean.class) return false;
        if (r == int.class) return 0;
        if (r == short.class) return (short) 0;
        if (r == String.class) return "";
        if (r == Optional.class) return Optional.empty();
        if (r == List.class) return List.of();
        if (r.isEnum()) return r.getEnumConstants()[0];
        return r.isInterface() ? children.computeIfAbsent(m, k -> of(r).make()) : null;
    }
}
