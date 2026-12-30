package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;

/** Vach dung mong ngan hai cum nut tren cung mot hang. */
public final class Upright extends JComponent {

    @Override
    public Dimension getPreferredSize() { return new Dimension(9, 18); }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(Palette.now().line());
        g.fillRect(getWidth() / 2, 0, 1, getHeight());
    }
}
