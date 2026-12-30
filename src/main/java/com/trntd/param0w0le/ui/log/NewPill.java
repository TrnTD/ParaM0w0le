package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Bang cuon co nut noi "3 new" o goc duoi, chi hien khi co dong moi ma nguoi dung dang doc cho khac. */
final class NewPill extends JPanel {

    private static final int EDGE = 10;

    private final JScrollPane scroll;
    private final FlatButton button;

    NewPill(JScrollPane scroll, Runnable go) {
        super(null);
        this.scroll = scroll;
        setOpaque(false);
        button = new FlatButton("", FlatButton.Style.PRIMARY, go) {
            /** Nen mau panel ben duoi de goc bo tron khong lo chu cua bang. */
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Look.smooth(g);
                g2.setColor(Palette.now().panel());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.small();
        button.setToolTipText("Go to the newest line");
        button.setVisible(false);
        add(button);
        add(scroll);
    }

    void count(int n) {
        button.text(n + " new");
        button.setVisible(n > 0);
        revalidate();
    }

    /** Hai thanh phan chong len nhau, nen Swing phai ve lai ca nut khi bang ve lai. */
    @Override
    public boolean isOptimizedDrawingEnabled() { return false; }

    @Override
    public Dimension getPreferredSize() { return scroll.getPreferredSize(); }

    @Override
    public void doLayout() {
        scroll.setBounds(0, 0, getWidth(), getHeight());
        Dimension d = button.getPreferredSize();
        int bar = scroll.getVerticalScrollBar().isVisible() ? scroll.getVerticalScrollBar().getWidth() : 0;
        button.setBounds(getWidth() - bar - EDGE - d.width, getHeight() - EDGE - d.height, d.width, d.height);
    }
}
