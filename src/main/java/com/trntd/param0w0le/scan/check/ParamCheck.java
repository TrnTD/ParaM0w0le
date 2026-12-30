package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;

/** Mot phep kiem tra tren tung param. base la request khong bi sua. */
public interface ParamCheck {

    ScanKind kind();

    void check(ScanContext c, Req base, InsertionPoint p);

    /** So lan lap lai de chac chan trang da vao cache. */
    int FILL = 5;

    /** Request POST, PUT, PATCH hau nhu khong bao gio duoc cache. */
    static boolean cacheable(Req r) { return !r.method().startsWith("P"); }

    static void fill(ScanContext c, Req poison) {
        for (int i = 0; i < FILL; i++) c.send(poison);
    }
}
