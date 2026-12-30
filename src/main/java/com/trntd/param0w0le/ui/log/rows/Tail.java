package com.trntd.param0w0le.ui.log.rows;

import javax.swing.BoundedRangeModel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;

/**
 * Dang o cuoi bang thi chay theo dong moi. Cuon len, hoac chon mot dong de doc, thi dung yen. Cuon xuong het thi chay theo lai.
 */
public final class Tail {

    /** Con cach cuoi bang chung nay thi van coi la dang o cuoi. */
    private static final int NEAR = 24;

    private final JScrollBar bar;
    private final JTable table;
    private boolean end = true;
    private int longest;
    private int seen;

    public Tail(JScrollPane scroll, JTable table) {
        this.bar = scroll.getVerticalScrollBar();
        this.table = table;
        bar.getModel().addChangeListener(e -> moved());
    }

    public boolean following() { return end && table.getSelectedRowCount() == 0; }

    private boolean atEnd() {
        BoundedRangeModel m = bar.getModel();
        return m.getValue() + m.getExtent() >= m.getMaximum() - NEAR;
    }

    /** Bang dai ra hay khung doi co thi vi tri cuoi doi theo, do khong phai la nguoi dung cuon. */
    private void moved() {
        BoundedRangeModel m = bar.getModel();
        boolean resized = m.getMaximum() != longest || m.getExtent() != seen;
        longest = m.getMaximum();
        seen = m.getExtent();
        if (resized && following()) toEnd(); else end = atEnd();
    }

    public void toEnd() {
        end = true;
        bar.setValue(bar.getMaximum());
    }

    /** Noi dung vua doi sang thu khac: xem tu cuoi neu no con dang chay, khong thi doc tu dau. */
    public void restart(boolean fromEnd) {
        end = fromEnd;
        bar.setValue(fromEnd ? bar.getMaximum() : 0);
        end = fromEnd;
    }
}
