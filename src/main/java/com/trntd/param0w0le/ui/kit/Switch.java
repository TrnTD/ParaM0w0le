package com.trntd.param0w0le.ui.kit;

import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Consumer;

/** Cong tac bat tat: bat thi xanh la. partial = chi bat o mot so API, xanh nhat va nut o giua. */
public final class Switch extends JToggleButton {

    private boolean partial;
    private final KeyRing ring = new KeyRing(this);

    public Switch(String accessibleName, boolean value, Consumer<Boolean> onChange) {
        super("", value);
        getAccessibleContext().setAccessibleName(accessibleName);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> onChange.accept(isSelected()));
    }

    public void show(boolean value, boolean partial) {
        if (isSelected() != value) setSelected(value);
        if (this.partial != partial) {
            this.partial = partial;
            repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(36, 21); }

    @Override
    public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override
    public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = Look.smooth(g);
        int y = (getHeight() - 19) / 2;
        Color green = Tone.GREEN.solid();
        Color track = isSelected() ? green : partial ? MarkColors.blend(green, p.bg(), 0.55) : p.off();
        g2.setColor(isEnabled() ? track : MarkColors.blend(track, p.bg(), 0.4));
        g2.fillRoundRect(1, y, 34, 19, 19, 19);
        g2.setColor(isSelected() ? Tone.GREEN.onStrong() : Color.WHITE);
        g2.fillOval(isSelected() ? 18 : partial ? 10 : 3, y + 2, 15, 15);
        if (ring.shown()) {
            g2.setColor(p.focus());
            g2.drawRoundRect(0, y - 1, 35, 20, 20, 20);
        }
        g2.dispose();
    }
}
