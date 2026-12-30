package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Mark;

import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** O mau nho canh ten mau. */
public record MarkIcon(Mark mark) implements Icon {

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(MarkColors.solid(mark));
        g2.fillRoundRect(x, y, 12, 12, 4, 4);
        g2.dispose();
    }

    @Override
    public int getIconWidth() { return 12; }

    @Override
    public int getIconHeight() { return 12; }
}
