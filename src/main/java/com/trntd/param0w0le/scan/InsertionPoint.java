package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.net.Req;

import java.util.function.Function;

/** Mot cho trong request co the thay gia tri. input la ten loai, vi du "query param". */
public record InsertionPoint(String name, String input, String value, Function<String, Req> builder) {

    public Req build(String payload) { return builder.apply(payload); }
}
