package com.trntd.param0w0le.ui.kit;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Nut mo danh sach chon mot gia tri. Muc dau la "khong loc", chon muc khac thi nut sang len. */
public final class Picker<T> extends FlatButton {

    private record Item<T>(String label, T value, boolean header) { }

    private final List<Item<T>> items = new ArrayList<>();
    private final Runnable onChange;
    private T value;
    private int maxWidth = 260;
    private boolean lights = true;

    public Picker(Runnable onChange) {
        super("", Style.NORMAL, null);
        this.onChange = onChange;
        setBorder(Look.pad(5, 10, 5, 24));
        setHorizontalAlignment(LEFT);
        addActionListener(e -> open());
        opensWithDown();
    }

    public Picker<T> item(String label, T v) {
        items.add(new Item<>(label, v, false));
        if (items.size() == 1) pick(v);
        return this;
    }

    public Picker<T> header(String label) {
        items.add(new Item<>(label, null, true));
        return this;
    }

    /** Cho nut hep hon muc dai nhat, chu thua se bi cat. */
    public Picker<T> atMost(int width) {
        maxWidth = width;
        return this;
    }

    /** Cao bang FlatButton.small(), van chua cho cho mui ten. */
    @Override
    public Picker<T> small() {
        setBorder(Look.pad(3, 10, 3, 24));
        return this;
    }

    /** Danh cho nut khong phai bo loc, vi du thu tu sap xep: chon muc nao cung khong sang. */
    public Picker<T> steady() {
        lights = false;
        on(false);
        return this;
    }

    public T value() { return value; }

    public void pick(T v) {
        value = v;
        items.stream().filter(i -> !i.header && Objects.equals(i.value, v)).findFirst().ifPresent(i -> text(i.label));
        on(lights && !Objects.equals(v, items.stream().filter(i -> !i.header).findFirst().map(Item::value).orElse(null)));
    }

    private void open() {
        JPopupMenu m = new JPopupMenu();
        for (Item<T> i : items) {
            if (i.header) {
                JLabel h = Look.soft(i.label);
                h.setBorder(Look.pad(6, 10, 2, 10));
                m.add(h);
                continue;
            }
            JMenuItem x = new JMenuItem(i.label);
            x.putClientProperty("html.disable", Boolean.TRUE);
            if (Objects.equals(i.value, value)) {
                x.setFont(x.getFont().deriveFont(Font.BOLD));
                x.setForeground(Tone.ROSE.strong());
            }
            x.addActionListener(e -> {
                pick(i.value);
                onChange.run();
            });
            m.add(x);
        }
        m.show(this, 0, getHeight() + 2);
    }

    /** Rong vua cho muc dai nhat, de nut khong nhay khi doi gia tri. */
    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        if (items == null) return d;
        int w = 0;
        for (Item<T> i : items) if (!i.header) w = Math.max(w, getFontMetrics(Look.bold(0)).stringWidth(i.label));
        return new Dimension(Math.min(maxWidth, w + 36), d.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        chevron(g, 16);
    }
}
