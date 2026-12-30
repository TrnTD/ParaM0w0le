package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Clicks;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MarkColors;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.util.Text;
import com.trntd.param0w0le.ui.kit.RoundBack;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Container;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Cot trai o tab APIs: request goc cua API dang mo, roi moi ket qua cua no. Muc dang mo thi noi ro them. */
public final class FindRail extends JPanel {

    private final UiState state;
    private final FindingActions act;
    private final Consumer<JPopupMenu> menu;
    private final Stack body = new Stack();
    /** null dung dau, la request goc. */
    /** Nen co mau cach hai mep cot, khong thi khong thay goc bo. */
    private static final int SIDE = 4;

    private List<Finding> shown = List.of();
    private Component open;
    private String key = "";

    /** menu: dien menu chuot phai cho ket qua dang mo. */
    public FindRail(UiState state, FindingActions act, Consumer<JPopupMenu> menu) {
        super(new BorderLayout());
        this.state = state;
        this.act = act;
        this.menu = menu;
        add(Look.scroll(body, Palette.now().panel()));
        setFocusable(true);
        bind("UP", () -> step(-1));
        bind("DOWN", () -> step(1));
        bind("DELETE", () -> { if (state.finding() != null) act.delete(List.of(state.finding())); });
        bind("control M", () -> { if (state.finding() != null) act.note(List.of(state.finding())); });
        bind("control Z", state.undo::undo);
    }

    private void bind(String keys, Runnable action) {
        getInputMap().put(KeyStroke.getKeyStroke(keys), "rail " + keys);
        getActionMap().put("rail " + keys, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private void step(int by) {
        List<Finding> all = new ArrayList<>(shown);
        all.add(0, null);
        int next = Math.clamp(all.indexOf(state.finding()) + by, 0, all.size() - 1);
        pick(all.get(next));
    }

    private void pick(Finding f) { if (f == null) state.showOriginal(); else state.select(f); }

    /** a = null: chua co API nao. */
    public void refresh(ApiEntry a) {
        Rechecks.keepGoing(this);
        shown = a == null ? List.of() : state.engine.findings().of(a.id()).stream().sorted(Finding.PLACE).toList();
        Finding now = state.finding();
        // dang tick nhieu API thi phai noi ro day la ket qua cua API nao
        String where = a == null || state.ticked.of(state.here()).isEmpty() ? "this API" : a.label();
        String count = a == null ? "" : !shown.isEmpty() ? "Found on " + where + ": " + shown.stream().filter(f -> !f.falsePositive()).count() + wrongOnes()
                : a.active() ? "Nothing found yet" : a.jobs().stream().anyMatch(j -> j.state().over()) ? "Nothing found on " + where : "Not scanned yet";
        boolean typing = a != null && state.drafts.of(a) != null;
        StringBuilder k = new StringBuilder(a == null ? "" : a.id() + count).append('|').append(now == null ? 0 : now.id()).append(typing);
        shown.forEach(f -> k.append('|').append(FindingFacts.key(f)));
        if (key.contentEquals(k)) return;
        key = k.toString();
        body.removeAll();
        open = null;
        if (a != null) fill(now, count, typing);
        body.revalidate();
        body.repaint();
        if (open instanceof JComponent c) SwingUtilities.invokeLater(() -> c.scrollRectToVisible(new Rectangle(0, 0, 1, Math.min(c.getHeight(), getHeight()))));
    }

    private String wrongOnes() {
        long n = shown.stream().filter(Finding::falsePositive).count();
        return n == 0 ? "" : ", and " + Text.plural((int) n, "false positive");
    }

    private void fill(Finding now, String count, boolean typing) {
        Stack first = row(null, now == null, true);
        first.put(Look.label("Original request", Look.bold(0), Palette.now().ink()), 0);
        first.put(new WrapText(typing ? "Edited, not saved. The scans still use the old one" : "The scans start from this one. Click in it to edit"), 0);
        wire(first, null);
        WrapText n = new WrapText(count);
        n.setBorder(Look.pad(7, 12, 5, 12));
        body.put(n, 0);
        for (int i = 0; i < shown.size(); i++) {
            Finding f = shown.get(i);
            Stack r = row(f, f == now, i + 1 == shown.size() || !coloured(shown.get(i + 1), shown.get(i + 1) == now));
            FindingFacts.head(r, f);
            if (f == now) FindingFacts.details(r, f);
            else if (!f.tag().note().isEmpty()) r.put(new WrapText("Note: " + f.tag().note()), 1);
            wire(r, f);
        }
    }

    private static boolean coloured(Finding f, boolean selected) { return selected || f != null && f.tag().mark() != Mark.NONE; }

    /** rule: ke manh ben duoi. Canh nen co mau thi khong ke, vi se cat ngang goc bo. */
    private Stack row(Finding f, boolean selected, boolean rule) {
        Palette p = Palette.now();
        Color back = coloured(f, selected) ? MarkColors.row(f == null ? Mark.NONE : f.tag().mark(), selected, p.panel(), p.wash()) : null;
        Stack r = body.put(new Stack() {
            @Override
            protected void paintComponent(Graphics g) {
                if (back != null) RoundBack.paint(g, SIDE, 0, getWidth() - 2 * SIDE, getHeight() - 1, back, selected ? p.accent() : null);
                else if (rule) {
                    g.setColor(p.line());
                    g.fillRect(0, getHeight() - 1, getWidth(), 1);
                }
            }
        }, 0);
        r.setBorder(Look.pad(6, 12, 8, 12));
        if (selected) open = r;
        return r;
    }

    /** Bam vao bat ky chu nao trong dong cung la bam vao dong. */
    private void wire(Component c, Finding f) {
        Clicks.on(c, () -> {
            requestFocusInWindow();
            pick(f);
        });
        if (f != null) Clicks.menu(c, e -> {
            Point at = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), this);
            pick(f);
            JPopupMenu m = new JPopupMenu();
            menu.accept(m);
            m.addSeparator();
            m.add(MenuButton.item(f.falsePositive() ? "Restore" : "Mark as false positive", () -> act.falsePositive(List.of(f), !f.falsePositive())));
            m.add(MenuButton.item("Delete", () -> act.delete(List.of(f))));
            m.show(this, at.x, at.y);
        });
        if (c instanceof Container k) for (Component x : k.getComponents()) wire(x, f);
    }
}
