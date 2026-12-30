package com.trntd.param0w0le.ui.kit;

import javax.swing.BorderFactory;
import javax.swing.JSplitPane;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Hai khung keo duoc, vach keo de nguyen kieu mac dinh cua Burp. Bam dup vao vach de ve kich thuoc ban dau. */
public final class Splits {

    private Splits() { }

    /** weight: phan khung dau nhan them khi cua so to ra. */
    public static JSplitPane sideBySide(Component left, Component right, double weight) { return make(JSplitPane.HORIZONTAL_SPLIT, left, right, weight); }

    public static JSplitPane stacked(Component top, Component bottom, double weight) { return make(JSplitPane.VERTICAL_SPLIT, top, bottom, weight); }

    private static JSplitPane make(int way, Component a, Component b, double weight) {
        JSplitPane s = new JSplitPane(way, true, a, b);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.setResizeWeight(weight);
        // khung con hep hon noi dung thi cuon, khong chan viec keo
        a.setMinimumSize(new Dimension(180, 80));
        b.setMinimumSize(new Dimension(220, 34));
        if (s.getUI() instanceof BasicSplitPaneUI ui) {
            ui.getDivider().addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) s.resetToPreferredSizes(); }
            });
        }
        return s;
    }
}
