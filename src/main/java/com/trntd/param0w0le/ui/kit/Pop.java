package com.trntd.param0w0le.ui.kit;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Bang noi canh mot nut, o tren neu ben duoi het cho, tu dong khi bam ra ngoai. Dung JDialog vi o nhap chu trong popup thuong hay mat focus. */
public final class Pop {

    private static final int BLINK_NS = 250_000_000;
    private static final int GAP = 4;

    private JDialog open;
    private long closed;

    /** Mo, hoac dong neu dang mo. Canh phai thang voi canh phai cua nut. */
    public void toggle(JComponent anchor, JComponent content, int width) { toggle(anchor, content, width, false); }

    /** left: canh trai thang voi canh trai cua nut, dung cho danh sach chon. */
    void toggle(JComponent anchor, JComponent content, int width, boolean left) {
        // bam vao chinh nut do lam mat focus truoc, dung mo lai ngay
        if (open != null || System.nanoTime() - closed < BLINK_NS) {
            close();
            return;
        }
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(anchor));
        d.setUndecorated(true);
        JPanel box = new JPanel(new BorderLayout());
        box.setBorder(BorderFactory.createLineBorder(Palette.now().soft()));
        box.add(content);
        d.setContentPane(box);
        int h = content instanceof WidthSized s ? s.heightFor(width) : content.getPreferredSize().height;
        d.setSize(new Dimension(width + 2, h + 2));
        Rectangle at = new Rectangle(anchor.getLocationOnScreen(), anchor.getSize());
        d.setLocation(place(at, d.getSize(), screen(anchor), left));
        d.getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) { close(); }
        });
        open = d;
        d.setVisible(true);
    }

    /** Man hinh dang chua nut, tru thanh tac vu. */
    private static Rectangle screen(JComponent anchor) {
        GraphicsConfiguration c = anchor.getGraphicsConfiguration();
        Rectangle r = c.getBounds();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(c);
        return new Rectangle(r.x + in.left, r.y + in.top, r.width - in.left - in.right, r.height - in.top - in.bottom);
    }

    /** Duoi nut neu vua, khong thi tren nut, va khong bao gio lot ra ngoai man hinh. */
    static Point place(Rectangle anchor, Dimension box, Rectangle screen, boolean left) {
        int x = left ? anchor.x : anchor.x + anchor.width - box.width;
        int y = anchor.y + anchor.height + GAP;
        int above = anchor.y - GAP - box.height;
        if (y + box.height > screen.y + screen.height && above >= screen.y) y = above;
        return new Point(inside(x, box.width, screen.x, screen.width), inside(y, box.height, screen.y, screen.height));
    }

    private static int inside(int at, int size, int from, int room) { return Math.max(from, Math.min(at, from + room - size)); }

    public boolean isOpen() { return open != null; }

    public void close() {
        if (open == null) return;
        JDialog d = open;
        open = null;
        closed = System.nanoTime();
        d.dispose();
    }
}
