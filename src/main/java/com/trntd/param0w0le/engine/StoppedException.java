package com.trntd.param0w0le.engine;

/** Nem ra khi nguoi dung dung scan, de thoat nhanh khoi moi vong lap. */
public final class StoppedException extends RuntimeException {

    public StoppedException() { super("stopped", null, false, false); }
}
