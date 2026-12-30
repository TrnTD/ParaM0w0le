package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.ui.findings.compare.LineDiff;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JTextArea;
import javax.swing.text.BadLocationException;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Khung so sanh: to nen dong them bot, to sang doan chu quan trong, nhay toi tung cho khac. */
public final class MessageText extends JTextArea {

    private static final int BAR = 3;

    private List<LineDiff.Line> lines = List.of();
    private String marker = "";
    /** Dong dau cua cho khac dang xem, -1 neu chua chon. */
    private int current = -1;

    public MessageText() {
        Palette p = Palette.now();
        setEditable(false);
        setOpaque(false);
        setFont(Look.code());
        setForeground(p.ink());
        setCaretColor(p.ink());
        setSelectionColor(p.focus());
        setSelectedTextColor(p.raise());
        setLineWrap(true);
        setBorder(Look.pad(8, 10, 8, 10));
    }

    public void show(String text, String marker) {
        lines = List.of();
        current = -1;
        this.marker = marker;
        setText(text);
        setCaretPosition(0);
    }

    void show(List<LineDiff.Line> diff, String marker) {
        StringBuilder sb = new StringBuilder();
        for (LineDiff.Line l : diff) sb.append(l.mark() == '-' ? "− " : l.mark() == '~' ? "" : l.mark() + " ").append(l.text()).append('\n');
        show(sb.toString(), marker);
        lines = diff;
        repaint();
    }

    /** Cuon de dong nay nam gan dau khung, va danh dau ca cum. */
    void jump(int line) {
        current = line;
        repaint();
        try {
            int at = getLineStartOffset(line);
            setCaretPosition(at);
            Rectangle2D r = modelToView2D(at);
            if (r == null) return;
            int above = 2 * (int) r.getHeight();
            scrollRectToVisible(new Rectangle(0, Math.max(0, (int) r.getY() - above), 1, Math.max((int) r.getHeight(), getVisibleRect().height)));
        } catch (BadLocationException e) {
            // chu vua doi, khong con dong nay
        }
    }

    /** Chi ve phan dang nhin thay, trang dai den may cung khong cham. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Rectangle clip = g.getClipBounds() == null ? getVisibleRect() : g.getClipBounds();
        try {
            int first = getLineOfOffset(viewToModel2D(new Point2D.Double(0, clip.y)));
            int last = getLineOfOffset(viewToModel2D(new Point2D.Double(getWidth(), clip.y + clip.height)));
            for (int i = first; i <= last; i++) paintLine(g2, i);
        } catch (BadLocationException e) {
            // chu vua doi giua chung, lan ve sau se dung
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private void paintLine(Graphics2D g, int i) throws BadLocationException {
        Palette p = Palette.now();
        int from = getLineStartOffset(i);
        int to = Math.max(from, getLineEndOffset(i) - 1);
        char mark = i < lines.size() ? lines.get(i).mark() : ' ';
        if (mark == '~') {
            int y = (int) modelToView2D(from).getY();
            g.setColor(p.track());
            g.fillRect(0, y, getWidth(), (int) modelToView2D(from).getHeight());
        } else if (mark != ' ') {
            int y = (int) modelToView2D(from).getY();
            int h = (int) modelToView2D(to).getMaxY() - y;
            g.setColor(mark == '+' ? p.add() : p.del());
            g.fillRect(0, y, getWidth(), h);
            if (inCurrent(i)) {
                g.setColor(p.accent());
                g.fillRect(0, y, BAR, h);
            }
        }
        if (!marker.isEmpty()) paintMarker(g, from, getText(from, to - from), p.accent());
    }

    private boolean inCurrent(int line) {
        if (current < 0 || line < current) return false;
        for (int i = current; i <= line; i++) if (lines.get(i).mark() == ' ') return false;
        return true;
    }

    private void paintMarker(Graphics2D g, int start, String text, Color accent) throws BadLocationException {
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 90));
        for (int i = text.indexOf(marker); i >= 0; i = text.indexOf(marker, i + marker.length())) {
            Rectangle2D a = modelToView2D(start + i);
            Rectangle2D b = modelToView2D(start + i + marker.length());
            if (a.getY() == b.getY()) {
                box(g, a, b.getX() - a.getX());
                continue;
            }
            // doan chu bi xuong dong thi to tung ky tu
            for (int j = i; j < i + marker.length(); j++) box(g, modelToView2D(start + j), g.getFontMetrics(getFont()).charWidth(text.charAt(j)));
        }
    }

    private static void box(Graphics2D g, Rectangle2D at, double width) {
        g.fillRect((int) at.getX(), (int) at.getY(), (int) Math.ceil(width), (int) at.getHeight());
    }
}
