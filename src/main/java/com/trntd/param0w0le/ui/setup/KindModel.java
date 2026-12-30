package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ScanKind;

/** Noi giu lua chon scan: cac API dang lam, hay bo scan mac dinh trong tab Settings. */
public interface KindModel {

    Face face(ScanKind k);

    void tick(ScanKind k);

    void move(ScanKind k, int by);

    /** Cau huong dan tren danh sach. */
    String tip();
}
