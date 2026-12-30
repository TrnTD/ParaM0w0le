package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/** Hang nut tu xuong dong khi cot hep. */
public final class ButtonRow extends JPanel implements WidthSized {

    private static final int GAP = 6;

    public ButtonRow(Component... parts) {
        super(null);
        setOpaque(false);
        for (Component c : parts) add(c);
    }

    private int place(int full, boolean move) {
        Insets in = getInsets();
        int width = full - in.left - in.right;
        List<Component> row = new ArrayList<>();
        int x = 0;
        int y = in.top;
        for (Component c : getComponents()) {
            // nut dang an khong duoc de lai cho trong
            if (!c.isVisible()) continue;
            int w = c.getPreferredSize().width;
            if (x > 0 && x + w > width) {
                y += line(row, in.left, y, move) + GAP;
                row.clear();
                x = 0;
            }
            row.add(c);
            x += w + GAP;
        }
        return y + line(row, in.left, y, move) + in.bottom;
    }

    /** Mot hang, cac thanh phan canh giua theo chieu cao. Tra ve chieu cao cua hang. */
    private static int line(List<Component> row, int x, int y, boolean move) {
        int tall = row.stream().mapToInt(c -> c.getPreferredSize().height).max().orElse(0);
        for (Component c : row) {
            Dimension d = c.getPreferredSize();
            if (move) c.setBounds(x, y + (tall - d.height) / 2, d.width, d.height);
            x += d.width + GAP;
        }
        return tall;
    }

    /** Be rong khi moi nut nam tren mot dong. */
    public int lineWidth() {
        int w = 0;
        for (Component c : getComponents()) if (c.isVisible()) w += c.getPreferredSize().width + (w > 0 ? GAP : 0);
        return w + getInsets().left + getInsets().right;
    }

    @Override
    public int heightFor(int width) { return place(width, false); }

    @Override
    public Dimension getPreferredSize() { return new Dimension(200, place(getWidth() > 0 ? getWidth() : 400, false)); }

    @Override
    public void doLayout() { place(getWidth(), true); }
}
