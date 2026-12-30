package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;

/** Chu "Log" voi mui ten nho: chi xuong khi dang mo, chi ngang khi dang dong. */
final class LogToggle extends FlatButton {

    LogToggle(boolean open, Runnable flip) {
        super("Log", Style.TAB, flip);
        small();
        setBorder(Look.pad(2, 6, 2, 8));
        setFont(Look.bold(0));
        setIconTextGap(6);
        setIcon(new Arrow(open));
        setToolTipText(open ? "Close the log" : "Open the log");
        getAccessibleContext().setAccessibleName(open ? "Close the log" : "Open the log");
    }

    private record Arrow(boolean open) implements Icon {

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = Look.smooth(g);
            g2.setColor(Palette.now().soft());
            g2.fillPolygon(open ? new Polygon(new int[]{x, x + 8, x + 4}, new int[]{y + 2, y + 2, y + 7}, 3)
                    : new Polygon(new int[]{x + 2, x + 7, x + 2}, new int[]{y, y + 4, y + 8}, 3));
            g2.dispose();
        }

        @Override
        public int getIconWidth() { return 9; }

        @Override
        public int getIconHeight() { return 9; }
    }
}
