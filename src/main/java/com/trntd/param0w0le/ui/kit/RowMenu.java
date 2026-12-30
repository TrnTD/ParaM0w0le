package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Mark;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Menu chuot phai va phim tat cho mot bang hoac danh sach. Moi muc co the kem phim tat, bam phim hay bam menu deu nhu nhau.
 * Bam chuot phai vao dong chua chon thi chon dong do; bam vao dong dang chon thi giu nguyen ca nhom.
 */
public final class RowMenu {

    private final JComponent on;
    private final JPopupMenu menu = new JPopupMenu();
    private final List<Runnable> beforeShow = new ArrayList<>();

    public RowMenu(JTable table) {
        this((JComponent) table);
        watch(p -> {
            int r = table.rowAtPoint(p);
            if (r >= 0 && !table.isRowSelected(r)) table.setRowSelectionInterval(r, r);
        });
    }

    public RowMenu(JList<?> list) {
        this((JComponent) list);
        watch(p -> {
            int r = list.locationToIndex(p);
            if (r >= 0 && list.getCellBounds(r, r).contains(p) && !list.isSelectedIndex(r)) list.setSelectedIndex(r);
        });
    }

    private RowMenu(JComponent on) {
        this.on = on;
        bind("shift F10", this::openAtSelection);
        bind("CONTEXT_MENU", this::openAtSelection);
    }

    private void watch(Consumer<Point> select) {
        on.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { popup(e); }

            @Override
            public void mouseReleased(MouseEvent e) { popup(e); }

            private void popup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                on.requestFocusInWindow();
                select.accept(e.getPoint());
                open(e.getX(), e.getY());
            }
        });
    }

    /** Mo ngay duoi dong dang chon, dung cho phim tat va nut More. */
    public void openAtSelection() {
        Rectangle r = null;
        if (on instanceof JTable t && t.getSelectedRow() >= 0) r = t.getCellRect(t.getSelectedRow(), 0, true);
        if (on instanceof JList<?> l && l.getSelectedIndex() >= 0) r = l.getCellBounds(l.getSelectedIndex(), l.getSelectedIndex());
        open(r == null ? 0 : r.x + 20, r == null ? 0 : r.y + r.height);
    }

    /** Mo ngay duoi mot nut, cho nguoi khong biet bam chuot phai. */
    public void openUnder(JComponent button) {
        beforeShow.forEach(Runnable::run);
        menu.show(button, 0, button.getHeight() + 2);
    }

    private void open(int x, int y) {
        beforeShow.forEach(Runnable::run);
        menu.show(on, x, y);
    }

    /** key theo cach viet cua KeyStroke, vi du "control R" hoac "DELETE". Null neu khong co phim tat. */
    public RowMenu item(String text, String key, Runnable action) { return item(() -> text, key, () -> true, action); }

    public RowMenu item(String text, String key, BooleanSupplier enabled, Runnable action) { return item(() -> text, key, enabled, action); }

    /** text va enabled duoc hoi lai moi lan mo menu, vi du de hien "Delete 5 requests". */
    public RowMenu item(Supplier<String> text, String key, BooleanSupplier enabled, Runnable action) {
        JMenuItem m = new JMenuItem(text.get());
        Runnable guarded = () -> {
            if (enabled.getAsBoolean()) action.run();
        };
        m.addActionListener(e -> guarded.run());
        beforeShow.add(() -> {
            m.setText(text.get());
            m.setEnabled(enabled.getAsBoolean());
        });
        if (key != null) {
            m.setAccelerator(KeyStroke.getKeyStroke(key));
            bind(key, guarded);
        }
        menu.add(m);
        return this;
    }

    /** To do muc vua them, danh cho viec xoa. */
    public RowMenu red() {
        Component last = menu.getComponent(menu.getComponentCount() - 1);
        beforeShow.add(() -> last.setForeground(last.isEnabled() ? Tone.RED.strong() : null));
        return this;
    }

    public RowMenu separator() {
        menu.addSeparator();
        return this;
    }

    /** Menu con tuy y, vi du danh sach scan. fill duoc goi lai moi lan mo. */
    public RowMenu submenu(String text, BooleanSupplier enabled, Consumer<JMenu> fill) {
        JMenu m = new JMenu(text);
        beforeShow.add(() -> {
            m.removeAll();
            m.setEnabled(enabled.getAsBoolean());
            fill.accept(m);
        });
        menu.add(m);
        return this;
    }

    public RowMenu highlight(BooleanSupplier enabled, Consumer<Mark> pick) {
        return submenu("Highlight", enabled, m -> marks(pick).forEach(m::add));
    }

    static List<JMenuItem> marks(Consumer<Mark> pick) {
        List<JMenuItem> out = new ArrayList<>();
        for (Mark k : Mark.values()) {
            JMenuItem i = new JMenuItem(k.label, k == Mark.NONE ? null : new MarkIcon(k));
            i.addActionListener(e -> pick.accept(k));
            out.add(i);
        }
        return out;
    }

    private void bind(String key, Runnable action) {
        on.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), "row " + key);
        on.getActionMap().put("row " + key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }
}
