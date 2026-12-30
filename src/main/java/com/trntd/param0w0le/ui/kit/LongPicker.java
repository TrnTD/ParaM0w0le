package com.trntd.param0w0le.ui.kit;

import java.awt.Dimension;
import java.awt.Graphics;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Nut chon mot trong rat nhieu muc, vi du host hay API. Danh sach mo trong Pop, vi popup thuong khong go chu tim duoc. */
public class LongPicker<T> extends FlatButton {

    private static final int WIDTH = 210;

    private final String any;
    private final T none;
    private final Function<T, String> label;
    private final Runnable onChange;
    private final Pop pop = new Pop();
    private List<T> items = List.of();
    private T value;

    /** any: chu cua muc dau tien, nghia la khong loc. none: gia tri cua muc do. */
    public LongPicker(String any, T none, Function<T, String> label, Runnable onChange) {
        super(any, null);
        this.any = any;
        this.none = none;
        this.value = none;
        this.label = label;
        this.onChange = onChange;
        setBorder(Look.pad(5, 10, 5, 24));
        setHorizontalAlignment(LEFT);
        addActionListener(e -> open());
        opensWithDown();
    }

    /** Khong gom muc "khong loc". */
    public void items(List<T> all) { items = List.copyOf(all); }

    public List<T> items() { return items; }

    public T value() { return value; }

    /** Doi gia tri ma khong bao cho ai. */
    public void pick(T v) {
        value = v;
        boolean all = Objects.equals(v, none);
        text(name(v));
        String t = all ? null : hint(v);
        // dat lai thi chu goi y dang hien bi tat
        if (!Objects.equals(t, getToolTipText())) setToolTipText(t);
        on(!all);
    }

    /** Chu goi y khi dang loc theo muc nay, vi chu tren nut co the bi cat. */
    protected String hint(T v) { return name(v); }

    private String name(T v) { return Objects.equals(v, none) ? any : label.apply(v); }

    private void open() {
        PickList<T> list = choices();
        pop.toggle(this, list, list.width(getWidth()), true);
    }

    PickList<T> choices() {
        return new PickList<>(items, none, value, this::name, v -> {
            pop.close();
            pick(v);
            onChange.run();
        }, pop::close);
    }

    /** Cao bang FlatButton.small(). */
    @Override
    public LongPicker<T> small() {
        setBorder(Look.pad(3, 10, 3, 24));
        return this;
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(WIDTH, super.getPreferredSize().height); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        chevron(g, 16);
    }
}
