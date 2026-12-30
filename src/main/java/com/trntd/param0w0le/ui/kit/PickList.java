package com.trntd.param0w0le.ui.kit;

import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Noi dung bang chon cua LongPicker: danh sach cuon duoc, nhieu muc thi co o tim. Chuot va ban phim deu dung duoc. */
final class PickList<T> extends JPanel {

    private static final int MANY = 10;
    private static final int ROWS = 14;
    private static final int MIN_WIDTH = 220;
    private static final int MAX_WIDTH = 480;

    private final List<T> items;
    private final T none;
    private final T now;
    private final Function<T, String> name;
    private final Consumer<T> onPick;
    private final DefaultListModel<T> shown = new DefaultListModel<>();
    final JList<T> list = new JList<>(shown) {

        /** Muc qua dai thi cat bang dau ba cham, khong sinh thanh cuon ngang. */
        @Override
        public boolean getScrollableTracksViewportWidth() { return true; }
    };
    /** Null khi it muc, luc do nhin la thay. */
    final SearchField search;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    /** none: muc "khong loc", dung dau va an di khi dang tim. now: muc dang chon. close: dong ma khong chon gi. */
    PickList(List<T> items, T none, T now, Function<T, String> name, Consumer<T> onPick, Runnable close) {
        super(new BorderLayout(0, 6));
        this.items = items;
        this.none = none;
        this.now = now;
        this.name = name;
        this.onPick = onPick;
        Palette p = Palette.now();
        setBackground(p.panel());
        setBorder(Look.pad(6, 6, 6, 6));
        list.setFont(Look.font());
        list.setBackground(p.panel());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new Row());
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { if (rowAt(e.getPoint()) >= 0) list.setSelectedIndex(rowAt(e.getPoint())); }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && rowAt(e.getPoint()) >= 0) pick(rowAt(e.getPoint()));
            }
        };
        list.addMouseListener(mouse);
        list.addMouseMotionListener(mouse);
        key(list, "ENTER", () -> pick(list.getSelectedIndex()));
        key(list, "SPACE", () -> pick(list.getSelectedIndex()));
        search = items.size() > MANY ? new SearchField("Type to search", 20, this::fill) : null;
        if (search != null) {
            key(search, "ENTER", () -> pick(list.getSelectedIndex()));
            key(search, "DOWN", () -> move(1));
            key(search, "UP", () -> move(-1));
            key(search, "PAGE_DOWN", () -> move(ROWS - 1));
            key(search, "PAGE_UP", () -> move(1 - ROWS));
            // Esc lan dau bo chu dang tim, lan sau dong bang
            key(search, "ESCAPE", () -> { if (search.getText().isEmpty()) close.run(); else search.setText(""); });
            add(search, BorderLayout.NORTH);
        }
        fill();
        list.setVisibleRowCount(Math.min(ROWS, shown.size()));
        body.setOpaque(false);
        JScrollPane scroll = Look.scroll(list, p.panel());
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) { showSelected(); }
        });
        body.add(scroll, "list");
        Stack nothing = new Stack();
        nothing.setBorder(Look.pad(8, 10, 8, 10));
        nothing.put(new WrapText("Nothing matches this search."), 0);
        body.add(nothing, "nothing");
        add(body);
        fill();
    }

    /** Rong vua muc dai nhat, trong muc cho phep. */
    int width(int atLeast) {
        int w = list.getPreferredSize().width + 34;
        return Math.max(Math.max(atLeast, MIN_WIDTH), Math.min(MAX_WIDTH, w));
    }

    boolean empty() { return shown.isEmpty(); }

    private int rowAt(Point p) {
        int i = list.locationToIndex(p);
        return i >= 0 && list.getCellBounds(i, i).contains(p) ? i : -1;
    }

    private void fill() {
        String q = search == null ? "" : search.query();
        shown.clear();
        if (q.isEmpty()) shown.addElement(none);
        shown.addAll(items.stream().filter(t -> q.isEmpty() || name.apply(t).toLowerCase().contains(q)).toList());
        cards.show(body, shown.isEmpty() ? "nothing" : "list");
        if (shown.isEmpty()) return;
        list.setSelectedIndex(q.isEmpty() ? Math.max(0, shown.indexOf(now)) : 0);
        showSelected();
    }

    /** Khi khung chua co kich thuoc ma cuon thi muc "khong loc" bi day khuat len tren. */
    private void showSelected() { if (list.getVisibleRect().height > 0) list.ensureIndexIsVisible(list.getSelectedIndex()); }

    private void pick(int row) { if (row >= 0) onPick.accept(shown.get(row)); }

    private void move(int by) {
        if (shown.isEmpty()) return;
        int i = Math.clamp(list.getSelectedIndex() + by, 0, shown.size() - 1);
        list.setSelectedIndex(i);
        list.ensureIndexIsVisible(i);
    }

    private static void key(JComponent c, String key, Runnable run) {
        c.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), "pick " + key);
        c.getActionMap().put("pick " + key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { run.run(); }
        });
    }

    private final class Row extends DefaultListCellRenderer {

        Row() { putClientProperty("html.disable", Boolean.TRUE); }

        @Override
        @SuppressWarnings("unchecked")
        public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean focus) {
            super.getListCellRendererComponent(l, name.apply((T) v), i, sel, false);
            boolean current = v.equals(now);
            setBorder(Look.pad(4, 10, 4, 10));
            setFont(current ? Look.bold(0) : Look.font());
            setForeground(current ? Tone.ROSE.strong() : Palette.now().ink());
            setBackground(sel ? Tone.PLAIN.tint(true) : Palette.now().panel());
            setToolTipText(getText().length() > 50 ? getText() : null);
            return this;
        }
    }
}
