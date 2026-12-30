package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.ui.kit.WidthSized;

import javax.swing.JComponent;
import java.awt.Component;
import java.awt.Dimension;

/** Ten muc cai dat va duong dan "Reset" ngay sau ten. Het cho thi duong dan xuong dong. */
final class NameLine extends JComponent implements WidthSized {

    private static final int GAP = 8;

    private final Component name;
    private final Component link;

    NameLine(Component name, Component link) {
        this.name = name;
        this.link = link;
        add(name);
        add(link);
    }

    private boolean fits(int width) { return !link.isVisible() || name.getPreferredSize().width + GAP + link.getPreferredSize().width <= width; }

    @Override
    public int heightFor(int width) {
        int one = Math.max(name.getPreferredSize().height, link.isVisible() ? link.getPreferredSize().height : 0);
        return fits(width) ? one : name.getPreferredSize().height + link.getPreferredSize().height;
    }

    @Override
    public Dimension getPreferredSize() {
        int w = getWidth() > 0 ? getWidth() : name.getPreferredSize().width + (link.isVisible() ? GAP + link.getPreferredSize().width : 0);
        return new Dimension(w, heightFor(w));
    }

    @Override
    public void doLayout() {
        Dimension n = name.getPreferredSize();
        Dimension l = link.getPreferredSize();
        boolean one = fits(getWidth());
        int h = one ? getHeight() : n.height;
        name.setBounds(0, (h - n.height) / 2, Math.min(getWidth(), n.width), n.height);
        link.setBounds(one ? n.width + GAP : 0, one ? (h - l.height) / 2 : n.height, Math.min(getWidth(), l.width), l.height);
    }
}
