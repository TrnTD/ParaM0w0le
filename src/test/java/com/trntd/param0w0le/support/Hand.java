package com.trntd.param0w0le.support;

import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JWindow;
import javax.swing.KeyStroke;
import javax.swing.JPopupMenu;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.Popup;
import javax.swing.PopupFactory;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

/**
 * Chuot va phim gia: gui su kien vao mot cua so that dat ngoai man hinh, nen Swing xu ly y nhu nguoi dung bam.
 * Khong dung toi con tro that, menu va thong bao khong hien len man hinh. Moi ham goi tren luong giao dien.
 */
public final class Hand implements AutoCloseable {

    private static final int AWAY = -20_000;

    private final JWindow window = new JWindow();
    private final PopupFactory popups = PopupFactory.getSharedInstance();
    private Point at = new Point();
    private int down;
    private JPopupMenu menu;

    public Hand(JComponent content, int width, int height) {
        PopupFactory.setSharedInstance(new PopupFactory() {
            @Override
            public Popup getPopup(Component owner, Component c, int x, int y) {
                // menu phai nam trong mot khung nao do, Swing hoi cha cua no
                new javax.swing.JPanel().add(c);
                return new Popup() {
                    @Override
                    public void show() { }

                    @Override
                    public void hide() { }
                };
            }
        });
        window.setFocusableWindowState(false);
        window.setContentPane(content);
        window.setBounds(AWAY, AWAY, width, height);
        window.setVisible(true);
        settle();
    }

    /** Xep lai ngay, khong cho vong lap su kien. */
    public void settle() { for (int i = 0; i < 4; i++) window.validate(); }

    public static Point row(JTable t, int row, int column) { return middle(t.getCellRect(row, column, true)); }

    public static Point row(JList<?> l, int row) { return middle(l.getCellBounds(row, row)); }

    private static Point middle(Rectangle r) { return new Point(r.x + Math.min(20, r.width / 2), r.y + r.height / 2); }

    public static Point middle(Component c) { return new Point(c.getWidth() / 2, c.getHeight() / 2); }

    public void press(Component c, Point p) { press(c, p, 0); }

    /** held: InputEvent.CTRL_DOWN_MASK, SHIFT_DOWN_MASK. */
    public void press(Component c, Point p, int held) {
        settle();
        if (c instanceof JComponent j && j.getParent() != null) j.scrollRectToVisible(new Rectangle(p.x, p.y - 8, 1, 16));
        at = SwingUtilities.convertPoint(c, p, window);
        if (!window.getBounds().contains(at.x + AWAY, at.y + AWAY)) throw new AssertionError("Outside the window: " + at);
        down = held;
        send(MouseEvent.MOUSE_PRESSED, held | InputEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1, 1, false);
    }

    /** Giu chuot va keo toi cho khac. */
    public void drag(Component c, Point p) {
        at = SwingUtilities.convertPoint(c, p, window);
        send(MouseEvent.MOUSE_DRAGGED, down | InputEvent.BUTTON1_DOWN_MASK, MouseEvent.NOBUTTON, 0, false);
    }

    /** Tha chuot ngay tai cho dang dung. */
    public void release() {
        send(MouseEvent.MOUSE_RELEASED, down, MouseEvent.BUTTON1, 1, false);
        send(MouseEvent.MOUSE_CLICKED, down, MouseEvent.BUTTON1, 1, false);
    }

    /** Dua chuot di khi khong giu nut nao. */
    public void move() { send(MouseEvent.MOUSE_MOVED, 0, MouseEvent.NOBUTTON, 0, false); }

    /** between: viec xay ra dung luc nut chuot dang bi giu, vi du mot nhip cap nhat. */
    public void click(Component c, Point p, int held, Runnable between) {
        press(c, p, held);
        between.run();
        release();
    }

    public void rightClick(Component c, Point p, Runnable between) {
        settle();
        at = SwingUtilities.convertPoint(c, p, window);
        send(MouseEvent.MOUSE_PRESSED, InputEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, 1, false);
        between.run();
        send(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, 1, true);
        send(MouseEvent.MOUSE_CLICKED, 0, MouseEvent.BUTTON3, 1, false);
        MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
        menu = path.length > 0 && path[0] instanceof JPopupMenu m ? m : null;
        MenuSelectionManager.defaultManager().clearSelectedPath();
    }

    /** Menu ma lan bam chuot phai vua roi mo ra, null neu khong co. */
    public JPopupMenu menu() { return menu; }

    /** Phim di qua bang phim tat that cua thanh phan, khong can cua so co focus. */
    public static void key(JComponent on, String stroke) {
        KeyStroke k = KeyStroke.getKeyStroke(stroke);
        SwingUtilities.processKeyBindings(new KeyEvent(on, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), k.getModifiers(), k.getKeyCode(), KeyEvent.CHAR_UNDEFINED));
    }

    private void send(int id, int modifiers, int button, int clicks, boolean popup) {
        window.dispatchEvent(new MouseEvent(window, id, System.currentTimeMillis(), modifiers, at.x, at.y, clicks, popup, button));
    }

    @Override
    public void close() {
        window.dispose();
        PopupFactory.setSharedInstance(popups);
    }
}
