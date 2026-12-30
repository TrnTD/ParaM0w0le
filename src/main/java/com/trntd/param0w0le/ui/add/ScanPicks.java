package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.model.ScanGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SideRow;
import com.trntd.param0w0le.ui.kit.Stack;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import java.awt.GridLayout;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Cac o chon scan trong hop thoai them API. Nho lua chon lan truoc cho toi khi tat Burp. */
final class ScanPicks extends Stack {

    /** Null: chua chon lan nao, dung bo mac dinh trong tab Settings. */
    private static Set<ScanKind> last;

    private final Map<ScanKind, JCheckBox> kinds = new EnumMap<>(ScanKind.class);
    private final List<ScanKind> usual;
    private final Runnable onChange;

    /** usual: bo scan mac dinh, cung la thu tu chay. */
    ScanPicks(List<ScanKind> usual, Runnable onChange) {
        this.usual = usual;
        this.onChange = onChange;
        put(new SideRow(Look.heading("Scans to run"), Look.row(6, button("The usual", usual),
                button("All", List.of(ScanKind.values())), button("None", List.of()))), 0);
        JPanel p = new JPanel(new GridLayout(1, ScanGroup.values().length, 20, 0));
        p.setOpaque(false);
        for (ScanGroup g : ScanGroup.values()) {
            Stack col = new Stack();
            col.put(Look.soft(g.label), 0);
            for (ScanKind k : ScanKind.in(g)) {
                JCheckBox b = box(k.label, (last == null ? usual : last).contains(k));
                b.setToolTipText(k.warning.isEmpty() ? k.description : k.description + " " + k.warning);
                b.addActionListener(e -> onChange.run());
                kinds.put(k, b);
                col.put(b, 1);
            }
            p.add(col);
        }
        put(p, 6);
    }

    static JCheckBox box(String text, boolean on) {
        JCheckBox b = new JCheckBox(text, on);
        b.setOpaque(false);
        b.setFont(Look.font());
        b.setForeground(Palette.now().ink());
        b.setBorder(Look.pad(2, 0, 2, 0));
        return b;
    }

    private FlatButton button(String text, Collection<ScanKind> set) { return new FlatButton(text, () -> choose(set)).small(); }

    void choose(Collection<ScanKind> set) {
        kinds.forEach((k, b) -> b.setSelected(set.contains(k)));
        onChange.run();
    }

    /** Theo thu tu se chay: thu tu cua bo mac dinh truoc, con lai theo thu tu tren man hinh. */
    List<ScanKind> chosen() {
        return Stream.concat(usual.stream(), kinds.keySet().stream()).distinct().filter(k -> kinds.get(k).isSelected()).toList();
    }

    /** Lan mo hop thoai sau se tick san nhung scan nay. */
    void remember() { last = Set.copyOf(chosen()); }
}
