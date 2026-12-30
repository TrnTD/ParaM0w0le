package com.trntd.param0w0le.settings;

/** Cach cac scan doc cai dat. Gia tri doc truc tiep nen doi giua chung la co tac dung ngay. */
public interface Options {

    Object value(String key);

    default boolean on(String key) { return (Boolean) value(key); }

    default int number(String key) { return (Integer) value(key); }

    default String text(String key) { return (String) value(key); }
}
