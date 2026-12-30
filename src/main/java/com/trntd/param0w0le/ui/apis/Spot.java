package com.trntd.param0w0le.ui.apis;

/** Cho con tro dang chi vao trong bang API. row = -1: ngoai moi dong. n: dong thu may trong o Found, chi dung cho FIND, FOLD va RESTORE. */
record Spot(int row, What what, int n) {

    enum What {
        GRIP, TICK, UP, DOWN, FIND,
        /** Dong "2 more" hoac "3 false positives" trong o Found. */
        FOLD,
        /** Nut bo danh dau bao nham. */
        RESTORE, GO, STOP, MENU, SETUP,
        /** Nut dang mo hoac khe giua hai nut: bam vao khong co gi xay ra. */
        OFF, ROW;

        /** Bam vao day thi lam mot viec rieng, nen khong keo duoc tu day. */
        boolean button() { return this != ROW && this != GRIP && this != OFF; }
    }

    static final Spot NONE = new Spot(-1, What.ROW, 0);

    static Spot of(int row, What what) { return new Spot(row, what, 0); }

    boolean is(int r, What w) { return row == r && what == w; }
}
