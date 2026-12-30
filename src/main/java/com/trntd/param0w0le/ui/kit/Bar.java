package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Thanh tien do. */
public final class Bar extends JComponent {

    private final int thickness;
    private double value;
    private boolean idle;

    public Bar(int thickness) { this.thickness = thickness; }

    public void show(double value, boolean idle) {
        if (Math.abs(this.value - value) < 0.0005 && this.idle == idle) return;
        this.value = value;
        this.idle = idle;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(60, thickness); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(p.track());
        g2.fillRoundRect(0, 0, getWidth(), thickness, thickness, thickness);
        int w = (int) Math.round(getWidth() * value);
        if (w > 0) {
            // xong het thi xanh, dang chay thi hong, dung giua chung thi vang
            g2.setColor((value >= 1 ? Tone.GREEN : idle ? Tone.AMBER : Tone.ROSE).vivid());
            g2.fillRoundRect(0, 0, Math.max(thickness, w), thickness, thickness, thickness);
        }
        g2.dispose();
    }
}
