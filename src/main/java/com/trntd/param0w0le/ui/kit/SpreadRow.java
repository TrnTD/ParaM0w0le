package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;

/** Phan ben trai va hang nut ben phai tren cung mot dong. Khong du cho thi hang nut xuong dong duoi. */
public final class SpreadRow extends JPanel implements WidthSized {

    private static final int GAP = 16;
    private static final int BELOW = 6;

    private final Component left;
    private final ButtonRow right;
    private final int atLeast;
    private boolean pinned;

    public SpreadRow(ButtonRow left, ButtonRow right) { this(left, 0, right); }

    /** atLeast: phan ben trai can rong toi thieu bay nhieu moi doc duoc. */
    public SpreadRow(Component left, int atLeast, ButtonRow right) {
        super(null);
        this.left = left;
        this.right = right;
        this.atLeast = atLeast;
        setOpaque(false);
        add(left);
        add(right);
    }

    /** Hang nut ben phai luon o goc tren, khong du cho thi phan ben trai tu xuong dong. */
    public SpreadRow pinned() {
        pinned = true;
        return this;
    }

    private int inner(int width) { return width - getInsets().left - getInsets().right; }

    private boolean fits(int width) { return pinned || (left instanceof ButtonRow b ? b.lineWidth() : atLeast) + GAP + right.lineWidth() <= inner(width); }

    private int leftHeight(int width) { return left instanceof WidthSized s ? s.heightFor(width) : left.getPreferredSize().height; }

    @Override
    public int heightFor(int width) {
        Insets in = getInsets();
        int w = inner(width);
        int h = fits(width) ? Math.max(leftHeight(w - GAP - right.lineWidth()), right.heightFor(w)) : leftHeight(w) + BELOW + right.heightFor(w);
        return in.top + in.bottom + h;
    }

    @Override
    public Dimension getPreferredSize() {
        int w = getWidth() > 0 ? getWidth() : 600;
        return new Dimension(w, heightFor(w));
    }

    @Override
    public void doLayout() {
        Insets in = getInsets();
        int w = inner(getWidth());
        if (!fits(getWidth())) {
            int h = leftHeight(w);
            left.setBounds(in.left, in.top, w, h);
            right.setBounds(in.left, in.top + h + BELOW, w, right.heightFor(w));
            return;
        }
        int r = right.lineWidth();
        int all = getHeight() - in.top - in.bottom;
        int lh = leftHeight(w - GAP - r);
        int rh = right.heightFor(w);
        left.setBounds(in.left, in.top + (all - lh) / 2, w - GAP - r, lh);
        int down = (all - rh) / 2;
        right.setBounds(getWidth() - in.right - r, in.top + (pinned ? Math.min(down, 2) : down), r, rh);
    }
}
