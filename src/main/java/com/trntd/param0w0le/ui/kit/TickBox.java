package com.trntd.param0w0le.ui.kit;

import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** O tick: trong, co dau, co mot phan, hoac co so thu tu chay. Danh sach tu ve thi goi thang paint(). */
public final class TickBox extends JToggleButton {

    public static final int SIZE = 16;

    /** OFF, SOME: chi mot so API co. ON. */
    public enum State { OFF, SOME, ON }

    private State state = State.OFF;
    private String number = "";
    private final KeyRing ring = new KeyRing(this);

    public TickBox(String accessibleName, Runnable onClick) {
        getAccessibleContext().setAccessibleName(accessibleName);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> {
            // trang thai that do du lieu quyet dinh, khong phai do cu bam
            setSelected(state == State.ON);
            onClick.run();
        });
    }

    /** number: so thu tu chay hien thay dau tick, rong neu khong can. */
    public void show(State s, String number) {
        if (state == s && this.number.equals(number)) return;
        state = s;
        this.number = number;
        setSelected(s == State.ON);
        repaint();
    }

    public State state() { return state; }

    public String number() { return number; }

    /** Rong hon o ve de de bam trung. */
    @Override
    public Dimension getPreferredSize() { return new Dimension(SIZE + 12, SIZE + 10); }

    @Override
    protected void paintComponent(Graphics g) {
        int x = (getWidth() - SIZE) / 2;
        int y = (getHeight() - SIZE) / 2;
        paint(g, x, y, state, number, isEnabled());
        if (!ring.shown()) return;
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(Palette.now().focus());
        g2.drawRoundRect(x - 3, y - 3, SIZE + 5, SIZE + 5, 8, 8);
        g2.dispose();
    }

    public static void paint(Graphics g, int x, int y, State s, String number, boolean enabled) {
        Palette p = Palette.now();
        Graphics2D g2 = Look.text(Look.smooth(g));
        Color fill = Tone.ROSE.solid();
        if (s == State.OFF) {
            g2.setColor(p.panel());
            g2.fillRoundRect(x, y, SIZE, SIZE, 5, 5);
            g2.setColor(enabled ? p.off() : MarkColors.blend(p.off(), p.bg(), 0.45));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(x + 1, y + 1, SIZE - 3, SIZE - 3, 5, 5);
        } else {
            g2.setColor(fill);
            g2.fillRoundRect(x, y, SIZE, SIZE, 5, 5);
            g2.setColor(Tone.ROSE.onStrong());
            if (!number.isEmpty()) {
                g2.setFont(Look.bold(-1));
                FontMetrics m = g2.getFontMetrics();
                g2.drawString(number, x + (SIZE - m.stringWidth(number)) / 2f, y + (SIZE - m.getHeight()) / 2f + m.getAscent());
            } else {
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D line = new Path2D.Double();
                line.moveTo(x + 4, y + 8);
                if (s == State.SOME) {
                    line.lineTo(x + 12, y + 8);
                } else {
                    line.lineTo(x + 7, y + 11);
                    line.lineTo(x + 12, y + 5);
                }
                g2.draw(line);
            }
        }
        g2.dispose();
    }
}
