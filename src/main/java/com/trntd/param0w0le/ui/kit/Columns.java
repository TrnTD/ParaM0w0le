package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Xep noi dung thanh nhieu cot cao gan bang nhau, so cot tuy be rong. Doc het cot nay moi sang cot ke tiep.
 * Thanh phan "di lien" luon nam cung cot voi thanh phan ngay truoc no.
 */
public class Columns extends JPanel implements WidthSized, Scrollable {

    private record Item(Component part, int gap, boolean joined) { }

    private final int least;
    private final int apart;
    private final List<Item> items = new ArrayList<>();
    /** Chieu cao da do o be rong nay, do lai khi noi dung doi. */
    private int[] tall;
    private int tallAt = -1;

    /** least: be rong nho nhat cua mot cot. apart: khoang cach giua hai cot. */
    public Columns(int least, int apart) {
        super(null);
        this.least = least;
        this.apart = apart;
        setOpaque(false);
        addHierarchyListener(e -> {
            if (getParent() instanceof JViewport v && v.getClientProperty(Columns.class) == null) {
                v.putClientProperty(Columns.class, true);
                v.addComponentListener(new ComponentAdapter() {
                    @Override
                    public void componentResized(ComponentEvent x) { revalidate(); }
                });
            }
        });
    }

    /** gap: khoang cach voi thanh phan phia tren, bo qua khi dung dau cot. */
    public <T extends Component> T put(T c, int gap, boolean joined) {
        items.add(new Item(c, gap, joined));
        add(c);
        return c;
    }

    @Override
    public void removeAll() {
        items.clear();
        super.removeAll();
    }

    @Override
    public void invalidate() {
        tallAt = -1;
        super.invalidate();
    }

    private int inner(int width) {
        Insets in = getInsets();
        return Math.max(1, width - in.left - in.right);
    }

    /** So cot vua voi be rong nay. */
    int count(int width) { return Math.max(1, (inner(width) + apart) / (least + apart)); }

    private int column(int width) { return Math.max(1, (inner(width) - apart * (count(width) - 1)) / count(width)); }

    private int[] measure(int width) {
        int w = column(width);
        if (tallAt == w && tall.length == items.size()) return tall;
        tall = items.stream().mapToInt(i -> i.part instanceof WidthSized s ? s.heightFor(w) : i.part.getPreferredSize().height).toArray();
        tallAt = w;
        return tall;
    }

    /** Dau cua tung doan phai di lien nhau. */
    private int next(int from) {
        int i = from + 1;
        while (i < items.size() && items.get(i).joined) i++;
        return i;
    }

    private int block(int[] h, int from, int to, boolean top) {
        int sum = 0;
        for (int i = from; i < to; i++) sum += h[i] + (top && i == from ? 0 : items.get(i).gap);
        return sum;
    }

    /** Chia cot voi chieu cao toi da nay. Tra ve vi tri dau tien cua tung cot. */
    private List<Integer> split(int[] h, int limit) {
        List<Integer> starts = new ArrayList<>(List.of(0));
        int y = 0;
        for (int i = 0; i < items.size(); i = next(i)) {
            int more = block(h, i, next(i), y == 0);
            if (y > 0 && y + more > limit) {
                starts.add(i);
                y = 0;
                more = block(h, i, next(i), true);
            }
            y += more;
        }
        return starts;
    }

    /** Chieu cao nho nhat ma noi dung van nam gon trong so cot nay. */
    private int limit(int[] h, int columns) {
        int hi = block(h, 0, items.size(), true);
        int lo = Math.max(1, hi / columns);
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            if (split(h, mid).size() <= columns && highest(h, mid) <= mid) hi = mid; else lo = mid + 1;
        }
        return hi;
    }

    private int highest(int[] h, int limit) {
        List<Integer> s = split(h, limit);
        int max = 0;
        for (int c = 0; c < s.size(); c++) max = Math.max(max, block(h, s.get(c), c + 1 < s.size() ? s.get(c + 1) : items.size(), true));
        return max;
    }

    @Override
    public int heightFor(int width) {
        Insets in = getInsets();
        if (items.isEmpty()) return in.top + in.bottom;
        return in.top + in.bottom + limit(measure(width), count(width));
    }

    @Override
    public void doLayout() {
        if (items.isEmpty() || getWidth() == 0) return;
        Insets in = getInsets();
        int[] h = measure(getWidth());
        int w = column(getWidth());
        List<Integer> starts = split(h, limit(h, count(getWidth())));
        for (int c = 0; c < starts.size(); c++) {
            int y = in.top;
            int from = starts.get(c);
            for (int i = from; i < (c + 1 < starts.size() ? starts.get(c + 1) : items.size()); i++) {
                y += i == from ? 0 : items.get(i).gap;
                items.get(i).part.setBounds(in.left + c * (w + apart), y, w, h[i]);
                y += h[i];
            }
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Container p = getParent();
        int w = p instanceof JViewport v && v.getWidth() > 0 ? v.getWidth() : getWidth() > 0 ? getWidth() : least;
        return new Dimension(w, heightFor(w));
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
}
