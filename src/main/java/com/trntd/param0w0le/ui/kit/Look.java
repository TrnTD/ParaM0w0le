package com.trntd.param0w0le.ui.kit;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.util.Map;

/** Font va vai ham tao thanh phan nho, de moi man hinh trong giong nhau. */
public final class Look {

    private static Font code = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private Look() { }

    public static void codeFont(Font f) { if (f != null) code = f; }

    public static Font code() { return code; }

    public static Font font() {
        Font f = UIManager.getFont("Label.font");
        return f == null ? new Font(Font.SANS_SERIF, Font.PLAIN, 12) : f.deriveFont(Font.PLAIN);
    }

    public static Font font(float bigger) { return font().deriveFont(font().getSize2D() + bigger); }

    public static Font bold(float bigger) { return font(bigger).deriveFont(Font.BOLD); }

    public static JLabel label(String text) { return label(text, font(), Palette.now().ink()); }

    public static JLabel soft(String text) { return label(text, font(), Palette.now().soft()); }

    public static JLabel title(String text) { return label(text, bold(4), Palette.now().ink()); }

    public static JLabel heading(String text) { return label(text, bold(1), Palette.now().ink()); }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        // ten API va gia tri tu may chu co the bat dau bang <html>, khong de Swing hieu do la HTML
        l.putClientProperty("html.disable", Boolean.TRUE);
        l.setText(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static Border pad(int top, int left, int bottom, int right) { return BorderFactory.createEmptyBorder(top, left, bottom, right); }

    public static Border lineBelow() { return BorderFactory.createMatteBorder(0, 0, 1, 0, Palette.now().line()); }

    public static JPanel row(int gap, Component... parts) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        p.setOpaque(false);
        // FlowLayout chua ca le trai, bo di cho thang hang voi phan khac
        p.setBorder(pad(0, -gap, 0, -gap));
        for (Component c : parts) p.add(c);
        return p;
    }

    public static JPanel panel(Color background) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(background);
        return p;
    }

    public static JScrollPane scroll(JComponent view, Color background) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.getViewport().setBackground(background);
        s.setBackground(background);
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.getHorizontalScrollBar().setUnitIncrement(18);
        // ranh cuon cung mau voi nen, khong thi hien thanh mot soc xam. Chi FlatLaf doc thuoc tinh nay
        String hex = String.format("#%06x", background.getRGB() & 0xffffff);
        String style = "track: " + hex + "; hoverTrackColor: " + hex;
        s.getVerticalScrollBar().putClientProperty("FlatLaf.style", style);
        s.getHorizontalScrollBar().putClientProperty("FlatLaf.style", style);
        return s;
    }

    /** Ban sao de tu ve chu, khu rang cua giong chu cua Swing. */
    public static Graphics2D text(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        if (Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints") instanceof Map<?, ?> hints) g2.addRenderingHints(hints);
        else g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }
}
