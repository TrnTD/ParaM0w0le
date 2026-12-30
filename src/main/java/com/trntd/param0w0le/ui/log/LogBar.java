package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Hang nut cua khung log: bo loc ben trai, cong cu ben phai. Hep thi o tim va o chon API co lai, hep nua thi xuong dong. */
final class LogBar extends JPanel {

    private static final int GAP = 6;
    private static final int APART = 10;

    private final List<Component> left = new ArrayList<>();
    private final List<Component> right = new ArrayList<>();
    /** Nhung thanh phan co lai duoc, va be rong nho nhat cua chung. */
    private final Map<Component, Integer> least = new HashMap<>();

    LogBar() {
        super(null);
        setOpaque(false);
        setBorder(Look.pad(5, 14, 5, 14));
    }

    void left(Component c) { left.add(add(c)); }

    void right(Component c) { right.add(add(c)); }

    LogBar shrinks(Component c, int to) {
        least.put(c, to);
        return this;
    }

    private static List<Component> visible(List<Component> l) { return l.stream().filter(Component::isVisible).toList(); }

    private static int wide(Component c) { return c.getPreferredSize().width; }

    private static int wide(List<Component> l) { return l.stream().mapToInt(LogBar::wide).sum() + GAP * Math.max(0, l.size() - 1); }

    private int spare(Component c) { return Math.max(0, wide(c) - least.getOrDefault(c, Integer.MAX_VALUE)); }

    /** Tra ve chieu cao phan ben trong. move = false thi chi do. */
    private int place(int width, boolean move) {
        List<Component> a = visible(left);
        List<Component> b = visible(right);
        int tools = b.isEmpty() ? 0 : APART + wide(b);
        if (wide(a) - spare(a) + tools <= width) {
            int h = Math.max(tall(a), tall(b));
            squeeze(a, width - tools, 0, h, move);
            row(b, width - wide(b), 0, h, move);
            return h;
        }
        int y = 0;
        for (List<Component> group : List.of(a, b)) {
            if (group.isEmpty()) continue;
            if (wide(group) - spare(group) > width) {
                y = wrap(group, width, y, move);
                continue;
            }
            squeeze(group, width, y, tall(group), move);
            y += tall(group) + GAP;
        }
        return y - GAP;
    }

    private int spare(List<Component> l) { return l.stream().mapToInt(this::spare).sum(); }

    /** Mot hang, thieu cho thi nhung thanh phan co lai duoc nhuong bot theo ti le. */
    private void squeeze(List<Component> l, int width, int y, int h, boolean move) {
        double part = wide(l) <= width ? 0 : (wide(l) - width) / (double) spare(l);
        int x = 0;
        for (Component c : l) {
            int w = wide(c) - (int) Math.ceil(spare(c) * part);
            put(c, x, y, w, h, move);
            x += w + GAP;
        }
    }

    /** Nhieu hang. Tra ve y cua hang tiep theo. */
    private int wrap(List<Component> l, int width, int y, boolean move) {
        List<Component> row = new ArrayList<>();
        for (Component c : l) {
            row.add(c);
            if (row.size() == 1 || wide(row) <= width) continue;
            row.remove(c);
            y += row(row, 0, y, tall(row), move) + GAP;
            row = new ArrayList<>(List.of(c));
        }
        return y + row(row, 0, y, tall(row), move) + GAP;
    }

    private static int tall(List<Component> l) { return l.stream().mapToInt(c -> c.getPreferredSize().height).max().orElse(0); }

    private int row(List<Component> l, int x, int y, int h, boolean move) {
        for (Component c : l) {
            put(c, x, y, wide(c), h, move);
            x += wide(c) + GAP;
        }
        return h;
    }

    private void put(Component c, int x, int y, int w, int row, boolean move) {
        if (!move) return;
        Insets in = getInsets();
        int h = c.getPreferredSize().height;
        c.setBounds(in.left + x, in.top + y + (row - h) / 2, w, h);
    }

    private int inner() {
        Insets in = getInsets();
        return (getWidth() > 0 ? getWidth() : 1_000) - in.left - in.right;
    }

    @Override
    public Dimension getPreferredSize() {
        Insets in = getInsets();
        return new Dimension(200, in.top + in.bottom + place(inner(), false));
    }

    @Override
    public void doLayout() { place(inner(), true); }
}
