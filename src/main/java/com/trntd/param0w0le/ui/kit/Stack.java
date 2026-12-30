package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/** Xep cac thanh phan tu tren xuong, rong bang nhau, cao vua du. Dat vao JScrollPane thi cuon doc. */
public class Stack extends JPanel implements Scrollable, WidthSized {

    private final int maxWidth;

    public Stack() { this(Integer.MAX_VALUE); }

    /** maxWidth giup dong chu khong qua dai tren man hinh rong. */
    public Stack(int maxWidth) {
        this.maxWidth = maxWidth;
        setOpaque(false);
        setLayout(new Vertical());
        addHierarchyListener(e -> {
            if (getParent() instanceof JViewport v && v.getClientProperty(Stack.class) == null) {
                v.putClientProperty(Stack.class, true);
                v.addComponentListener(new ComponentAdapter() {
                    @Override
                    public void componentResized(ComponentEvent x) { revalidate(); }
                });
            }
        });
    }

    /** Them mot thanh phan cach phan tren gap diem anh. */
    public <T extends Component> T put(T c, int gap) {
        add(c, Integer.valueOf(gap));
        return c;
    }

    @Override
    public int heightFor(int width) { return ((Vertical) getLayout()).height(this, width); }

    @Override
    public Dimension getPreferredSize() {
        int w = getParent() instanceof JViewport v && v.getWidth() > 0 ? v.getWidth() : getWidth();
        int natural = ((Vertical) getLayout()).width(this);
        return new Dimension(w > 0 ? w : Math.min(natural, 600), heightFor(w > 0 ? w : Math.min(natural, 600)));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(18, r.height - 36); }

    @Override
    public boolean getScrollableTracksViewportWidth() { return true; }

    @Override
    public boolean getScrollableTracksViewportHeight() { return false; }

    private final class Vertical implements LayoutManager, LayoutManager2 {

        private final java.util.Map<Component, Integer> gaps = new java.util.WeakHashMap<>();

        private int gap(Component c) { return gaps.getOrDefault(c, 0); }

        private int inner(Container p, int width) {
            Insets in = p.getInsets();
            return Math.min(maxWidth, width - in.left - in.right);
        }

        private int each(Component c, int width) {
            return c instanceof WidthSized s ? s.heightFor(width) : c.getPreferredSize().height;
        }

        int height(Container p, int width) {
            Insets in = p.getInsets();
            int h = in.top + in.bottom;
            for (Component c : p.getComponents()) if (c.isVisible()) h += gap(c) + each(c, inner(p, width));
            return h;
        }

        int width(Container p) {
            int w = 0;
            for (Component c : p.getComponents()) if (c.isVisible()) w = Math.max(w, c.getPreferredSize().width);
            return w + p.getInsets().left + p.getInsets().right;
        }

        @Override
        public void layoutContainer(Container p) {
            Insets in = p.getInsets();
            int w = inner(p, p.getWidth());
            int y = in.top;
            for (Component c : p.getComponents()) {
                if (!c.isVisible()) continue;
                int h = each(c, w);
                y += gap(c);
                c.setBounds(in.left, y, w, h);
                y += h;
            }
        }

        @Override
        public void addLayoutComponent(Component c, Object gap) { if (gap instanceof Integer i) gaps.put(c, i); }

        @Override
        public Dimension preferredLayoutSize(Container p) { return new Dimension(width(p), height(p, p.getWidth() > 0 ? p.getWidth() : width(p))); }

        @Override
        public Dimension minimumLayoutSize(Container p) { return new Dimension(40, 10); }

        @Override
        public Dimension maximumLayoutSize(Container p) { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }

        @Override
        public float getLayoutAlignmentX(Container p) { return 0; }

        @Override
        public float getLayoutAlignmentY(Container p) { return 0; }

        @Override
        public void invalidateLayout(Container p) { }

        @Override
        public void addLayoutComponent(String name, Component c) { }

        @Override
        public void removeLayoutComponent(Component c) { gaps.remove(c); }
    }
}
