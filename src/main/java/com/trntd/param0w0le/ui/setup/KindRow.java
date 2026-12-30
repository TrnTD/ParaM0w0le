package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.apis.RowPaint;
import com.trntd.param0w0le.ui.kit.Clicks;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.TickBox;
import com.trntd.param0w0le.ui.kit.WidthSized;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Mot scan trong danh sach: o tick de chay, ten de mo cai dat, hai nut doi thu tu. */
final class KindRow extends JPanel implements WidthSized {

    private static final int TICK = 28;
    private static final int ARROW = 20;
    private static final int CHEVRON = 22;

    private final ScanKind kind;
    private final TickBox tick;
    private final MoveButton up;
    private final MoveButton down;
    private Face face;
    private boolean open;
    private boolean hover;

    KindRow(ScanKind kind, KindModel model, Consumer<ScanKind> onOpen) {
        super(null);
        this.kind = kind;
        setOpaque(true);
        tick = new TickBox("Run " + kind.label, () -> model.tick(kind));
        up = new MoveButton(true, "Run " + kind.label + " earlier", () -> model.move(kind, -1));
        down = new MoveButton(false, "Run " + kind.label + " later", () -> model.move(kind, 1));
        add(tick);
        add(up);
        add(down);
        getAccessibleContext().setAccessibleName(kind.label);
        setToolTipText(kind.description);
        Clicks.on(this, () -> onOpen.accept(kind));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { hover(true); }

            @Override
            public void mouseExited(MouseEvent e) { hover(false); }
        });
        bind("ENTER", () -> onOpen.accept(kind));
        bind("RIGHT", () -> onOpen.accept(kind));
        bind("alt UP", () -> { if (up.isVisible() && up.isEnabled()) model.move(kind, -1); });
        bind("alt DOWN", () -> { if (down.isVisible() && down.isEnabled()) model.move(kind, 1); });
    }

    private void bind(String key, Runnable action) {
        tick.getInputMap().put(KeyStroke.getKeyStroke(key), "row " + key);
        tick.getActionMap().put("row " + key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private void hover(boolean v) {
        hover = v;
        repaint();
    }

    ScanKind kind() { return kind; }

    void show(Face f, boolean open) {
        if (f.equals(face) && open == this.open) return;
        face = f;
        this.open = open;
        tick.show(f.tick(), f.number());
        tick.setEnabled(f.can());
        up.setVisible(f.place() >= 0 && f.movable() > 1);
        down.setVisible(up.isVisible());
        up.setEnabled(f.place() > 0);
        down.setEnabled(f.place() < f.movable() - 1);
        repaint();
    }

    @Override
    public int heightFor(int width) { return getFontMetrics(Look.font()).getHeight() + 11; }

    @Override
    public Dimension getPreferredSize() { return new Dimension(300, heightFor(300)); }

    @Override
    public void doLayout() {
        tick.setBounds(6, 0, TICK, getHeight());
        int x = getWidth() - CHEVRON - 2 * ARROW;
        up.setBounds(x, 0, ARROW, getHeight());
        down.setBounds(x + ARROW, 0, ARROW, getHeight());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        g2.setColor(open ? p.wash() : hover ? p.raise() : p.panel());
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (open) {
            g2.setColor(p.accent());
            g2.fillRect(0, 0, 3, getHeight());
        }
        if (face == null) return;
        FontMetrics m = g2.getFontMetrics(Look.font());
        int y = (getHeight() - m.getHeight()) / 2 + m.getAscent();
        int right = getWidth() - CHEVRON - 2 * ARROW - 6;
        int word = Math.min(m.stringWidth(face.word().text()) + 4, right - 48 - RowPaint.width(g2, kind.label, Look.bold(0)));
        RowPaint.text(g2, face.word().text(), face.word().bold() ? Look.bold(0) : Look.font(), face.word().color(), right - word, y, word + 4);
        boolean has = face.tick() != TickBox.State.OFF;
        int x = 6 + TICK + 4;
        RowPaint.text(g2, kind.label, has ? Look.bold(0) : Look.font(), face.can() || has ? p.ink() : p.soft(), x, y, right - word - x - 8);
        int used = x + RowPaint.width(g2, kind.label, has ? Look.bold(0) : Look.font()) + 8;
        if (!face.small().isEmpty() && used + 40 < right - word) RowPaint.text(g2, face.small(), Look.font(-1), p.soft(), used, y, right - word - used - 8);
        g2.setColor(open ? p.accent() : p.soft());
        int cx = getWidth() - 14;
        int cy = getHeight() / 2;
        g2.drawPolyline(new int[]{cx, cx + 4, cx}, new int[]{cy - 4, cy, cy + 4}, 3);
        g2.dispose();
    }
}
