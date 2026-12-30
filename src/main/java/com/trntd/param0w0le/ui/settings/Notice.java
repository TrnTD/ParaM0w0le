package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.kit.WrapText;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;

/** Mot viec can nguoi dung quyet dinh: vach mau ben trai, vai dong chu va cac nut. */
final class Notice extends Stack {

    private static final int FEW = 4;
    private static final int BAR = 4;
    /** Nhat hon nen cua nut, de nut nam tren van noi. */
    private static final int WASH = 14;

    private final Tone tone;
    private boolean all;

    Notice(Tone tone) {
        this.tone = tone;
        setBorder(Look.pad(10, 14, 12, 14));
    }

    /** lines: chi tiet, dai qua thi chi hien vai dong va them nut xem het. */
    void show(String title, String text, List<String> lines, FlatButton... buttons) {
        removeAll();
        Palette p = Palette.now();
        put(Look.label(title, Look.bold(0), tone.strong()), 0);
        if (!text.isEmpty()) put(new WrapText(text, Look.font(), p.ink()), 3);
        ButtonRow row = new ButtonRow(buttons);
        boolean many = lines.size() > FEW + 1;
        List<String> shown = many && !all ? lines.subList(0, FEW) : lines;
        if (!shown.isEmpty()) put(new WrapText(String.join("\n", shown), Look.font(), p.ink()), 6);
        if (many) {
            row.add(new FlatButton(all ? "Show fewer" : "Show all " + lines.size(), () -> {
                all = !all;
                show(title, text, lines, buttons);
            }));
        }
        put(row, 10);
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Look.smooth(g);
        Color c = tone.strong();
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), WASH));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.setColor(c);
        g2.fillRoundRect(0, 0, BAR, getHeight(), BAR, BAR);
        g2.dispose();
        super.paintComponent(g);
    }
}
