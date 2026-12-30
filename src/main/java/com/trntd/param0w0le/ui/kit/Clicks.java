package com.trntd.param0w0le.ui.kit;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Gan hanh dong khi bam chuot. */
public final class Clicks {

    private Clicks() { }

    public static void on(Component c, Runnable action) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { if (e.getButton() == MouseEvent.BUTTON1) action.run(); }
        });
    }

    /** Chuot phai: Windows bao luc tha, may khac bao luc nhan. */
    public static void menu(Component c, Consumer<MouseEvent> action) {
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { if (e.isPopupTrigger()) action.accept(e); }

            @Override
            public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) action.accept(e); }
        });
    }
}
