package com.trntd.param0w0le.ui.kit;

import javax.swing.AbstractAction;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BasicStroke;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** O nhap chu co goi y mo. Esc de xoa. Vien mong de biet cho go chu; dang co chu tim thi vien tim nhu bo loc dang bat. */
public class SearchField extends JTextField {

    private static final int ARC = 10;
    private static final int SAVED_MS = 2_000;

    private final String hint;
    /** Chu mo trong o nhap gia tri, khong bien o do thanh bo loc. */
    private String placeholder = "";
    /** Dang bao la gia tri vua duoc luu. */
    private final Timer saved = new Timer(SAVED_MS, e -> repaint());

    public SearchField(String hint, int columns, Runnable onChange) {
        super(columns);
        saved.setRepeats(false);
        this.hint = hint;
        getAccessibleContext().setAccessibleName(hint);
        Palette p = Palette.now();
        setFont(Look.font());
        setForeground(p.ink());
        setCaretColor(p.ink());
        setBackground(p.raise());
        // nen va vien bo goc tu ve, cho giong cac nut ben canh
        setOpaque(false);
        setBorder(Look.pad(5, 9, 5, 9));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { repaint(); }

            @Override
            public void focusLost(FocusEvent e) { repaint(); }
        });
        if (onChange != null) {
            getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) { onChange.run(); }

                @Override
                public void removeUpdate(DocumentEvent e) { onChange.run(); }

                @Override
                public void changedUpdate(DocumentEvent e) { onChange.run(); }
            });
        }
        getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "clear");
        getActionMap().put("clear", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { setText(""); }
        });
    }

    public void placeholder(String text) {
        if (text.equals(placeholder)) return;
        placeholder = text;
        repaint();
    }

    /** O xanh len va co dau tich mot luc, de biet gia tri da duoc luu. */
    public void showSaved() {
        saved.restart();
        repaint();
    }

    public boolean showingSaved() { return saved.isRunning(); }

    /** Cao bang FlatButton.small(). */
    public SearchField small() {
        setBorder(Look.pad(3, 9, 3, 9));
        return this;
    }

    /** O khong co goi y la o nhap gia tri, khong phai bo loc. */
    private boolean filtering() { return !hint.isEmpty() && !getText().isBlank(); }

    private void tick(Graphics2D g) {
        int x = getWidth() - 18;
        int y = getHeight() / 2;
        g.setColor(Tone.GREEN.faded());
        g.fillRect(x - 3, 2, 17, getHeight() - 5);
        g.setColor(Tone.GREEN.strong());
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[]{x, x + 3, x + 9}, new int[]{y, y + 3, y - 4}, 3);
    }

    /** Chu dang tim, da viet thuong. */
    public String query() { return getText().strip().toLowerCase(); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = Look.smooth(g);
        boolean done = saved.isRunning();
        g2.setColor(done ? Tone.GREEN.faded() : filtering() ? Tone.ROSE.faded() : getBackground());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g2.setColor(done ? Tone.GREEN.strong() : isFocusOwner() ? p.focus() : filtering() ? Tone.ROSE.strong() : p.line());
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        super.paintComponent(g);
        if (done) tick(g2);
        if (!getText().isEmpty()) {
            g2.dispose();
            return;
        }
        g2.setFont(getFont());
        g2.setColor(p.soft());
        g2.drawString(hint.isEmpty() ? placeholder : hint, getInsets().left, getHeight() / 2 + (g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2);
        g2.dispose();
    }
}
