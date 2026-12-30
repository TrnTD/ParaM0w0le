package com.trntd.param0w0le.ui.kit;

import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Hang nut chon mot trong nhieu. */
public final class TabStrip extends JPanel {

    private final List<FlatButton> buttons = new ArrayList<>();
    private final IntConsumer onPick;
    private int selected;
    private boolean boxed;

    public TabStrip(IntConsumer onPick, String... names) {
        super(new FlowLayout(FlowLayout.LEFT, 2, 0));
        this.onPick = onPick;
        setOpaque(false);
        for (String n : names) {
            int i = buttons.size();
            FlatButton b = new FlatButton(n, FlatButton.Style.TAB, () -> pick(i));
            buttons.add(b);
            add(b);
        }
        show(0);
    }

    /** Nam gon trong mot o, dung cho viec doi cach xem trong cung mot man hinh. */
    public TabStrip boxed() {
        boxed = true;
        buttons.forEach(FlatButton::small);
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!boxed) return;
        Graphics2D g2 = Look.smooth(g);
        g2.setColor(Tone.PLAIN.faded());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.dispose();
    }

    private void pick(int i) {
        show(i);
        onPick.accept(i);
    }

    /** Doi nut dang chon ma khong goi lai onPick. */
    public void show(int i) {
        selected = i;
        for (int j = 0; j < buttons.size(); j++) buttons.get(j).on(j == i);
    }

    public int selected() { return selected; }

    public void name(int i, String text) { buttons.get(i).text(text); }
}
