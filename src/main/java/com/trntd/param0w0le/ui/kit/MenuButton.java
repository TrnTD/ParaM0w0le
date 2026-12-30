package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Nut "More": gom nhung viec it dung vao mot menu, de thanh cong cu khong dai ra. */
public final class MenuButton extends FlatButton {

    private record Item(Supplier<String> text, BooleanSupplier enabled, Tone tone, Runnable action) { }

    private final List<Item> items = new ArrayList<>();

    public MenuButton(String text) {
        super(text, null);
        setBorder(Look.pad(5, 12, 5, 26));
        addActionListener(e -> open());
        opensWithDown();
    }

    /** Nut mo mot menu co san o noi khac, vi du menu chuot phai cua bang. */
    public MenuButton(String text, Consumer<JComponent> open) {
        super(text, null);
        setBorder(Look.pad(5, 12, 5, 26));
        addActionListener(e -> open.accept(this));
        opensWithDown();
    }

    @Override
    public MenuButton small() {
        setBorder(Look.pad(3, 9, 3, 23));
        return this;
    }

    public MenuButton item(String text, Runnable action) { return item(() -> text, () -> true, Tone.PLAIN, action); }

    /** text va enabled duoc hoi lai moi lan mo. */
    public MenuButton item(Supplier<String> text, BooleanSupplier enabled, Tone tone, Runnable action) {
        items.add(new Item(text, enabled, tone, action));
        return this;
    }

    /** Menu voi chu va trang thai luc nay. */
    public JPopupMenu menu() {
        JPopupMenu m = new JPopupMenu();
        for (Item i : items) {
            JMenuItem x = new JMenuItem(i.text.get());
            x.setEnabled(i.enabled.getAsBoolean());
            if (i.tone != Tone.PLAIN) x.setForeground(i.tone.strong());
            x.addActionListener(e -> i.action.run());
            m.add(x);
        }
        return m;
    }

    private void open() {
        JPopupMenu m = menu();
        Dimension d = m.getPreferredSize();
        // khung log nam sat day cua so, khong du cho ben duoi thi mo len tren
        Window w = SwingUtilities.getWindowAncestor(this);
        int bottom = w == null ? 0 : SwingUtilities.convertPoint(this, 0, getHeight(), w).y + d.height;
        m.show(this, 0, w != null && bottom > w.getHeight() ? -d.height - 2 : getHeight() + 2);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        chevron(g, 17);
    }
}
