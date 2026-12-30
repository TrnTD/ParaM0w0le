package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.FileState.Kind;
import com.trntd.param0w0le.settings.SettingsHome;
import com.trntd.param0w0le.settings.Slot;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.SearchField;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Chup cac trang thai cua tab Settings va bo loc API cua tab Scans. Chay: gradlew snapshots -Pshots=settings.SettingsShots. */
public final class SettingsShots {

    private static final int[][] SIZES = {{1860, 980}, {1440, 860}, {1024, 640}};

    private SettingsShots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        Font f = new Font("Segoe UI", Font.PLAIN, 13);
        for (String k : List.of("Label", "Button", "CheckBox", "MenuItem", "TextField", "TextArea", "Table", "List")) UIManager.put(k + ".font", f);
        for (boolean dark : new boolean[]{false, true}) {
            UIManager.setLookAndFeel("com.formdev.flatlaf.Flat" + (dark ? "Dark" : "Light") + "Laf");
            try {
                shoot(out, dark);
            } catch (Exception | Error e) {
                // luong giao dien van song nen khong tu thoat
                e.printStackTrace();
                System.exit(1);
            }
        }
        System.exit(0);
    }

    private static void shoot(File out, boolean dark) throws Exception {
        String theme = dark ? "dark-" : "light-";
        Path dir = Files.createTempDirectory("shots");
        Path file = dir.resolve("param0w0le-settings.json");
        Slot old = Slot.memory();
        old.set("{\"shared\":{\"thread pool size\":\"3\",\"back off\":\"false\"}}");
        Lab lab = new Lab(DemoSite.site());
        SettingsHome home = new SettingsHome(lab.settings, Slot.memory(), Slot.memory(), old, new EventLog());
        lab.settings.home(home);
        lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY, ScanKind.HEADER));
        lab.engine.pause();
        MainTab[] tab = new MainTab[1];
        JFrame[] frame = new JFrame[1];
        UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(dark));
        Desk.ui(() -> {
            tab[0] = new MainTab(state);
            frame[0] = new JFrame();
            frame[0].setUndecorated(true);
            frame[0].setContentPane(tab[0]);
            state.go(UiState.View.SETTINGS);
        });
        save(frame[0], state, out, theme, "set-old");
        home.old().delete();
        home.saveTo(file.toString());
        await(home, Kind.SAVED);
        save(frame[0], state, out, theme, "set-saved");
        Files.writeString(file, "{\"shared\":{\"thread pool size\":3,\"back off\":false,\"confirmations\":9,\"skip flagged hosts\":true,\"canary\":\"zzz\",\"log max space\":50,\"nope\":1}}");
        home.checkFile();
        await(home, Kind.DIFFERENT);
        save(frame[0], state, out, theme, "set-different");
        Files.writeString(file, "oops");
        home.checkFile();
        await(home, Kind.BROKEN);
        save(frame[0], state, out, theme, "set-broken");
        home.saveTo(Files.writeString(dir.resolve("wall"), "x").resolve("s.json").toString());
        await(home, Kind.FAILED);
        save(frame[0], state, out, theme, "set-failed");
        home.stopSavingToFile();
        Desk.ui(() -> lab.settings.set(ScanKind.HEADER, "confirmations", 9));
        Desk.ui(() -> java.util.Arrays.stream(new String[]{"Headers"}).forEach(t -> Desk.find(frame[0].getContentPane(), javax.swing.JPanel.class,
                p -> t.equals(p.getAccessibleContext().getAccessibleName())).dispatchEvent(new java.awt.event.MouseEvent(Desk.find(frame[0].getContentPane(), javax.swing.JPanel.class,
                p -> t.equals(p.getAccessibleContext().getAccessibleName())), java.awt.event.MouseEvent.MOUSE_PRESSED, 0, 0, 60, 5, 1, false, 1))));
        save(frame[0], state, out, theme, "set-kind");
        Desk.ui(tab[0]::close);
        home.close();
        lab.engine.close();
    }

    private static void await(SettingsHome home, Kind k) throws Exception { Desk.until(() -> home.file().kind() == k); }

    private static void save(JFrame frame, UiState state, File out, String theme, String name) throws Exception {
        for (int[] s : SIZES) {
            SwingUtilities.invokeAndWait(() -> {
                frame.setSize(s[0], s[1]);
                frame.addNotify();
                state.refresh();
                for (int i = 0; i < 4; i++) layout(frame);
                Container c = frame.getContentPane();
                BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = img.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                c.paint(g);
                g.dispose();
                try {
                    ImageIO.write(img, "png", new File(out, theme + s[0] + "-" + name + ".png"));
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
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
