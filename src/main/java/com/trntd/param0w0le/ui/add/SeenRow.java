package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.ui.BurpActions.Seen;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JCheckBox;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import java.awt.Component;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** Mot dong co o tick trong danh sach site map. */
final class SeenRow extends JCheckBox implements ListCellRenderer<Seen> {

    /** Be rong vung o tick, bam vao day la tick ngay. */
    static final int BOX = 28;

    private final Predicate<Seen> picked;
    private final Predicate<Seen> known;
    private final BooleanSupplier hosts;

    SeenRow(Predicate<Seen> picked, Predicate<Seen> known, BooleanSupplier hosts) {
        this.picked = picked;
        this.known = known;
        this.hosts = hosts;
        putClientProperty("html.disable", Boolean.TRUE);
        setBorder(Look.pad(0, 8, 0, 8));
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends Seen> l, Seen v, int i, boolean sel, boolean focus) {
        Palette p = Palette.now();
        boolean old = known.test(v);
        setText(v.method() + "  " + (hosts.getAsBoolean() ? v.origin() : "") + v.path() + (old ? "   (already in your list)" : ""));
        setSelected(picked.test(v));
        setEnabled(!old);
        setFont(Look.font());
        setForeground(old ? p.soft() : v.method().equals("DELETE") ? p.warn() : p.ink());
        setBackground(sel ? p.wash() : p.raise());
        return this;
    }
}
