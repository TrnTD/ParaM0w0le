package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Parts;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/** Chup rieng Logger va khung log khi co danh dau, ghi chu, bo loc va chon nhieu dong. Tham so: thu muc luu anh. */
public final class LogSnapshots {

    private LogSnapshots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        Font f = new Font("Segoe UI", Font.PLAIN, 13);
        for (String k : List.of("Label", "Button", "CheckBox", "MenuItem", "Menu", "TextField", "TextArea", "Table", "List")) UIManager.put(k + ".font", f);
        for (boolean dark : new boolean[]{false, true}) {
            UIManager.setLookAndFeel("com.formdev.flatlaf.Flat" + (dark ? "Dark" : "Light") + "Laf");
            Lab lab = new Lab(DemoSite.site()).words("debug", "isAdmin", "x-forwarded-host", "page", "limit");
            lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY, ScanKind.HEADER));
            lab.engine.start();
            lab.await();
            List<LoggedRequest> all = lab.engine.requests().since(0).added();
            Mark[] marks = Mark.values();
            for (int i = 1; i < marks.length; i++) lab.engine.requests().mark(all.subList(i, i + 1), marks[i]);
            lab.engine.requests().note(all.subList(3, 5), "Reflected in the next link,\ntry with a cache buster");
            com.trntd.param0w0le.support.Desk.ui(() -> {
                UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(dark));
                MainTab tab = new MainTab(state);
                JFrame frame = new JFrame();
                frame.setUndecorated(true);
                frame.setContentPane(tab);
                frame.addNotify();
                state.go(UiState.View.LOGGER);
                JTable sent = Parts.find(tab, JTable.class, t -> t.getColumnCount() > 9);
                for (int[] size : new int[][]{{1440, 860}, {1024, 640}}) {
                    frame.setSize(size[0], size[1]);
                    String name = (dark ? "dark-" : "light-") + size[0];
                    sent.setRowSelectionInterval(2, 6);
                    sent.scrollRectToVisible(sent.getCellRect(0, 0, true));
                    save(frame, new File(out, name + "-marked.png"));
                    state.showRequests(state.engine.apis().get(1));
                    save(frame, new File(out, name + "-filtered.png"));
                    LoggerFilters filters = Parts.find(tab, LoggerView.class, v -> true).filters;
                    filters.only(all.get(0));
                    filters.pinHost(all.get(0).host());
                    save(frame, new File(out, name + "-pinned.png"));
                    Parts.button(Parts.find(tab, LoggerView.class, v -> true), "Clear filters").doClick(0);
                }
                Parts.button(Parts.find(tab, com.trntd.param0w0le.ui.log.LogPanel.class, p -> true), "Log").doClick(0);
                JTable log = Parts.find(tab, JTable.class, t -> t.getTableHeader() == null);
                if (log.getRowCount() > 1) log.setRowSelectionInterval(0, 1);
                frame.setSize(1440, 860);
                Parts.button(tab, "Clear").doClick(0);
                save(frame, new File(out, (dark ? "dark" : "light") + "-cleared.png"));
                tab.close();
                frame.dispose();
            });
            lab.engine.close();
        }
        System.exit(0);
    }

    private static void save(JFrame frame, File file) {
        Container content = frame.getContentPane();
        for (int i = 0; i < 4; i++) layout(frame);
        BufferedImage img = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        content.paint(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", file);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void layout(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            k.doLayout();
            for (Component x : k.getComponents()) layout(x);
        }
    }
}
