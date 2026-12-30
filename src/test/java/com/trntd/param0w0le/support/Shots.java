package com.trntd.param0w0le.support;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** Ve mot man hinh ra anh PNG ma khong hien cua so. */
public final class Shots {

    private Shots() { }

    /** Giao dien giong Burp: FlatLaf neu co, chu Segoe UI. */
    public static void look(boolean dark) throws Exception {
        for (String k : List.of("Label", "Button", "CheckBox", "MenuItem", "TextField", "TextArea", "Table", "List")) UIManager.put(k + ".font", new Font("Segoe UI", Font.PLAIN, 13));
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.Flat" + (dark ? "Dark" : "Light") + "Laf");
        } catch (ClassNotFoundException e) {
            // khong co FlatLaf thi dung giao dien mac dinh cua Java
        }
    }

    public static void save(JComponent content, int width, int height, File file) {
        JFrame f = new JFrame();
        f.setUndecorated(true);
        f.setContentPane(content);
        f.setSize(width, height);
        f.addNotify();
        save(f, file);
        f.dispose();
    }

    public static void save(JFrame frame, File file) {
        // cua so khong hien nen phai tu xep lai, vai lan vi chieu cao phu thuoc chieu rong
        for (int i = 0; i < 4; i++) layout(frame);
        Container c = frame.getContentPane();
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.paint(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void layout(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            k.doLayout();
            for (Component x : k.getComponents()) layout(x);
        }
    }
}
