package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import java.awt.Graphics;
import java.awt.Graphics2D;

/** Nut mui ten nho de doi thu tu chay. */
final class MoveButton extends FlatButton {

    private final boolean up;

    MoveButton(boolean up, String name, Runnable action) {
        super("", Style.TAB, action);
        this.up = up;
        setBorder(Look.pad(0, 0, 0, 0));
        setToolTipText(name);
        getAccessibleContext().setAccessibleName(name);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(isEnabled() ? Palette.now().ink() : Palette.now().line());
        int x = getWidth() / 2;
        int y = getHeight() / 2;
        int d = up ? 1 : -1;
        g2.fillPolygon(new int[]{x - 4, x + 4, x}, new int[]{y + 2 * d, y + 2 * d, y - 3 * d}, 3);
        g2.dispose();
    }
}
