package com.trntd.param0w0le.model;

/** Mau va ghi chu nguoi dung dat cho mot dong: API, ket qua hoac request. */
public final class Tag {

    private volatile Mark mark = Mark.NONE;
    private volatile String note = "";

    public Mark mark() { return mark; }
    public void mark(Mark m) { mark = m; }
    public String note() { return note; }
    public void note(String n) { note = n.strip(); }
}
