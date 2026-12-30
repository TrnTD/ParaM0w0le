package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Graphics;
import java.util.function.Consumer;

/** Nut mo mot menu nho. Noi dung menu duoc dien lai moi lan mo. */
final class MenuButton extends FlatButton {

    private final Consumer<JPopupMenu> fill;

    MenuButton(String text, Consumer<JPopupMenu> fill) {
        super(text, Style.NORMAL, null);
        this.fill = fill;
        setBorder(Look.pad(5, 12, 5, 25));
        addActionListener(e -> menu().show(this, 0, getHeight() + 2));
    }

    @Override
    public FlatButton small() {
        setBorder(Look.pad(3, 9, 3, 23));
        return this;
    }

    JPopupMenu menu() {
        JPopupMenu m = new JPopupMenu();
        fill.accept(m);
        return m;
    }

    static JMenuItem item(String text, Runnable action) {
        JMenuItem i = new JMenuItem();
        // ten API do may chu dat, khong de Swing hieu la HTML
        i.putClientProperty("html.disable", Boolean.TRUE);
        i.setText(text);
        i.addActionListener(e -> action.run());
        return i;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        chevron(g, 18);
    }
}
