package com.trntd.param0w0le.ui.setup;

import java.awt.Rectangle;

/** De cua so Set up scans mo ngoai man hinh khi test, khong nhay ra truoc mat nguoi dang lam viec. */
public final class SetupAway {

    private SetupAway() { }

    public static void set() { SetupWindow.last = new Rectangle(-20_000, -20_000, 1180, 640); }
}
