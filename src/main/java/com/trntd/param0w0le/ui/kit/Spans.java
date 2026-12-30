package com.trntd.param0w0le.ui.kit;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.stream.Collectors;

/** Mot dong chu gom nhieu doan, moi doan mot mau. Het cho thi cat va them dau ba cham. */
public final class Spans extends JComponent {

    public record Span(String text, Color color, boolean bold) {

        public static Span soft(String text) { return new Span(text, Palette.now().soft(), false); }

        public static Span of(String text, Tone tone, boolean bold) { return new Span(text, tone.strong(), bold); }
    }

    private static final String CUT = "...";

    private final String between;
    private List<Span> spans = List.of();

    /** between: chu nam giua hai doan. */
    public Spans(String between) {
        this.between = between;
        setFont(Look.font());
    }

    public void show(List<Span> next) {
        if (next.equals(spans)) return;
        spans = List.copyOf(next);
        revalidate();
        repaint();
    }

    public String text() { return spans.stream().map(Span::text).collect(Collectors.joining(between)); }

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public String getAccessibleName() { return text(); }

                @Override
                public AccessibleRole getAccessibleRole() { return AccessibleRole.LABEL; }
            };
        }
        return accessibleContext;
    }

    private FontMetrics metrics(Span s) { return getFontMetrics(s.bold ? getFont().deriveFont(Font.BOLD) : getFont()); }

    @Override
    public Dimension getPreferredSize() {
        int w = 0;
        for (Span s : spans) w += metrics(s).stringWidth(s.text) + (w > 0 ? getFontMetrics(getFont()).stringWidth(between) : 0);
        return new Dimension(w + 1, getFontMetrics(getFont()).getHeight());
    }

    @Override
    protected void paintComponent(Graphics g) {
        FontMetrics plain = getFontMetrics(getFont());
        paint(g, spans, between, getFont(), 0, (getHeight() - plain.getHeight()) / 2 + plain.getAscent(), getWidth());
    }

    /** Ve thang len mot dong tu ve. y la chan chu. Khong cho thi cat va them dau ba cham. */
    public static void paint(Graphics g, List<Span> spans, String between, Font font, int from, int y, int width) {
        Graphics2D g2 = Look.text(g);
        FontMetrics plain = g2.getFontMetrics(font);
        int x = from;
        int end = from + width;
        for (Span s : spans) {
            if (x > from) {
                g2.setFont(font);
                g2.setColor(Palette.now().soft());
                g2.drawString(between, x, y);
                x += plain.stringWidth(between);
            }
            FontMetrics m = s.bold ? g2.getFontMetrics(font.deriveFont(Font.BOLD)) : plain;
            String t = s.text;
            boolean cut = x + m.stringWidth(t) > end;
            while (cut && !t.isEmpty() && x + m.stringWidth(t + CUT) > end) t = t.substring(0, t.length() - 1);
            g2.setFont(m.getFont());
            g2.setColor(s.color);
            g2.drawString(cut ? t + CUT : t, x, y);
            if (cut) break;
            x += m.stringWidth(t);
        }
        g2.dispose();
    }

    public static int width(FontMetrics plain, FontMetrics bold, List<Span> spans) {
        return spans.stream().mapToInt(s -> (s.bold ? bold : plain).stringWidth(s.text)).sum();
    }
}
