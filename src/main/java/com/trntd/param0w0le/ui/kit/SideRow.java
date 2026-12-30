package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;

/** Hang co phan chu ben trai gian ra, phan dieu khien ben phai giu kich thuoc rieng. */
public class SideRow extends JPanel implements WidthSized {

    private static final int GAP = 18;

    private final Component left;
    private final Component right;

    public SideRow(Component left, Component right) {
        super(null);
        this.left = left;
        this.right = right;
        setOpaque(false);
        add(left);
        add(right);
    }

    private int leftWidth(int width) {
        Insets in = getInsets();
        return Math.max(20, width - in.left - in.right - right.getPreferredSize().width - GAP);
    }

    private int leftHeight(int width) {
        return left instanceof WidthSized s ? s.heightFor(leftWidth(width)) : left.getPreferredSize().height;
    }

    @Override
    public int heightFor(int width) {
        Insets in = getInsets();
        return in.top + in.bottom + Math.max(leftHeight(width), right.getPreferredSize().height);
    }

    @Override
    public Dimension getPreferredSize() {
        Insets in = getInsets();
        int w = getWidth() > 0 ? getWidth() : left.getPreferredSize().width + right.getPreferredSize().width + GAP + in.left + in.right;
        return new Dimension(w, heightFor(w));
    }

    @Override
    public void doLayout() {
        Insets in = getInsets();
        int h = getHeight() - in.top - in.bottom;
        Dimension r = right.getPreferredSize();
        int lh = leftHeight(getWidth());
        left.setBounds(in.left, in.top + (h - lh) / 2, leftWidth(getWidth()), lh);
        right.setBounds(getWidth() - in.right - r.width, in.top + (h - r.height) / 2, r.width, r.height);
    }
}
