package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiGroup;

/** API them vao thi dat o dau. group = null va name = null: khong vao nhom nao. name: tao nhom moi ten nay, moi host mot nhom. */
public record Into(ApiGroup group, String name) {

    public static final Into NOWHERE = new Into(null, null);

    public static Into group(ApiGroup g) { return new Into(g, null); }

    /** name rong thi tu dat ten Group 1, Group 2... */
    public static Into fresh(String name) { return new Into(null, name); }

    boolean anywhere() { return group != null || name != null; }
}
