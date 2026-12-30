package com.trntd.param0w0le.ui.apis;

import java.util.List;

/**
 * Vi tri cac cot cua bang API luc nay. x va w xep theo thu tu cua Col, cot dang an co w = 0.
 * name: cho danh cho ten ket qua. effect: du cho de ghi ca tac dung cua ket qua.
 */
record ApiCols(List<Col> shown, int[] x, int[] w, int name, boolean effect, boolean groups) {

    /** Khoang trong o cuoi moi cot. */
    static final int GAP = 14;

    /** Trong cot tick: tay cam de keo nam truoc GRIP_END, o tick ve tu TICK_AT. */
    static final int GRIP_END = 18;
    static final int TICK_AT = 22;

    boolean has(Col c) { return shown.contains(c); }

    int x(Col c) { return x[c.ordinal()]; }

    /** Cho de ve chu trong cot. */
    int room(Col c) { return Math.max(0, w[c.ordinal()] - GAP); }

    int end(Col c) { return x(c) + w[c.ordinal()]; }

    /** Cot tai vi tri nay, cot cuoi neu qua ben phai. */
    Col at(int px) {
        for (Col c : shown) if (px < end(c)) return c;
        return Col.SETUP;
    }

    /** Mep trai cua nut Set up scans va cua nut chay, chung cho moi dong. */
    int setupAt() { return x(Col.SETUP); }

    int runAt() { return end(Col.RUN) - RowButtons.RUN; }
}
