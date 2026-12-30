package com.trntd.param0w0le.ui.kit;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

/**
 * Nut bam phang, khong vien. Nut thuong nen trung tinh, dat tone() thi chi chu co mau.
 * Dang bat thi nen nhat cung mau va chu dam. Chi nut PRIMARY moi co nen dam.
 */
public class FlatButton extends JButton {

    /** TAB: nut chuyen man hinh, khong co nen cho toi khi dua chuot vao hoac dang chon. */
    public enum Style { NORMAL, PRIMARY, TAB }

    private final Style style;
    private Tone tone;
    private boolean on;
    private final KeyRing ring = new KeyRing(this);

    public FlatButton(String text, Runnable action) { this(text, Style.NORMAL, action); }

    public FlatButton(String text, Style style, Runnable action) {
        this.style = style;
        this.tone = style == Style.PRIMARY ? Tone.ROSE : Tone.PLAIN;
        putClientProperty("html.disable", Boolean.TRUE);
        setText(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(Look.pad(5, 12, 5, 12));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        restyle();
        if (action != null) addActionListener(e -> action.run());
    }

    public FlatButton small() {
        setBorder(Look.pad(3, 9, 3, 9));
        return this;
    }

    /** Chi dung khi nut can duoc de y, xem Tone. */
    public FlatButton tone(Tone t) {
        if (tone == t) return this;
        tone = t;
        restyle();
        repaint();
        return this;
    }

    public Tone tone() { return tone; }

    public boolean on() { return on; }

    public void on(boolean v) {
        if (on == v) return;
        on = v;
        getAccessibleContext().setAccessibleDescription(v ? "selected" : "");
        restyle();
        repaint();
    }

    /** Chi dat chu khi that su doi, tranh ve lai moi nhip. */
    public void text(String t) { if (!t.equals(getText())) setText(t); }

    private boolean filled() { return style == Style.PRIMARY; }

    /** Nut khong nen cho toi khi dua chuot vao. */
    private boolean bare() { return !on && style == Style.TAB; }

    /** Mau cua nut luc dang bat. Nut thuong dang bat thi sang mau hong nhu tab dang mo. */
    private Tone lit() { return tone == Tone.PLAIN ? Tone.ROSE : tone; }

    /** Mau chu luc dang tat. */
    protected Color offInk() { return style == Style.TAB ? Palette.now().soft() : tone.strong(); }

    private void restyle() {
        setFont(on || style == Style.PRIMARY ? Look.bold(0) : Look.font());
        setForeground(filled() ? tone.onStrong() : on ? lit().strong() : offInk());
        // FlatLaf ve chu cua nut bi tat bang mau xam rieng cua no, chi thuoc tinh nay doi duoc
        Color off = Tone.PLAIN.fadedText();
        putClientProperty("FlatLaf.style", String.format("disabledText: #%06x", off.getRGB() & 0xffffff));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Look.smooth(g);
        boolean hover = getModel().isRollover() && isEnabled();
        Color fill = !isEnabled() ? bare() ? null : Tone.PLAIN.faded()
                : filled() ? hover ? tone.solidHover() : tone.solid()
                : on ? lit().tint(hover)
                : bare() && !hover ? null
                : Tone.PLAIN.tint(hover && !bare());
        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        }
        if (ring.shown()) {
            g2.setColor(Palette.now().focus());
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    /** Nut mo danh sach thi phim mui ten xuong cung mo, nhu o chon binh thuong. */
    protected final void opensWithDown() {
        registerKeyboardAction(e -> doClick(0), KeyStroke.getKeyStroke("DOWN"), JComponent.WHEN_FOCUSED);
    }

    /** Mui ten nho cho nut mo danh sach, cung mau voi chu. */
    protected final void chevron(Graphics g, int right) {
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(isEnabled() ? getForeground() : Tone.PLAIN.fadedText());
        int x = getWidth() - right;
        int y = getHeight() / 2 - 2;
        g2.drawLine(x, y, x + 4, y + 4);
        g2.drawLine(x + 4, y + 4, x + 8, y);
        g2.dispose();
    }
}
