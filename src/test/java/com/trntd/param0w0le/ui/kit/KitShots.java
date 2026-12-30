package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Parts;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.log.LogPanel;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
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
import java.util.List;
import java.util.stream.IntStream;

/** Chup bang mau cua moi nut, bang chon, va khung log khi loc. Tham so: thu muc ra. */
public final class KitShots {

    private KitShots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        Font f = new Font("Segoe UI", Font.PLAIN, 13);
        for (String k : List.of("Label", "Button", "MenuItem", "TextField", "Table", "List")) UIManager.put(k + ".font", f);
        for (boolean dark : new boolean[]{false, true}) {
            try {
                UIManager.setLookAndFeel("com.formdev.flatlaf.Flat" + (dark ? "Dark" : "Light") + "Laf");
            } catch (ClassNotFoundException e) {
                // khong co FlatLaf thi dung giao dien mac dinh cua Java
            }
            String theme = dark ? "dark-" : "light-";
            Lab lab = new Lab(DemoSite.site()).words("debug", "isAdmin");
            var apis = lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY)).added();
            lab.engine.start();
            lab.await();
            lab.log.warn("The server is overloaded, slowing down to 10 requests per second");
            lab.log.add(LogLevel.ERROR, apis.get(1).id(), apis.get(1).label(), "Query params: no answer from the server", 0);
            SwingUtilities.invokeAndWait(() -> {
                Palette.dark(dark);
                Look.codeFont(new Font("Consolas", Font.PLAIN, 13));
                save(kit(), 760, 0, new File(out, theme + "kit.png"));
                List<String> hosts = IntStream.range(0, 30).mapToObj(i -> "https://api" + i + ".shop.test").toList();
                PickList<String> all = new PickList<>(hosts, "", hosts.get(2), s -> s.isEmpty() ? "Every host" : s, s -> { }, () -> { });
                save(all, all.width(200), all.getPreferredSize().height, new File(out, theme + "pick.png"));
                all.search.setText("zzz");
                save(all, all.width(200), 200, new File(out, theme + "pick-none.png"));
                UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(dark));
                LogPanel log = new LogPanel(state, new LogPanel.Dock() {
                    @Override
                    public void collapsed(boolean v) { }

                    @Override
                    public void maximised(boolean v) { }
                });
                // khung log dong san
                Parts.button(log, "Log").doClick(0);
                log.refresh();
                for (int w : new int[]{1860, 1440, 1024, 700}) save(log, w, 230, new File(out, theme + "log-" + w + ".png"));
                ApiPicker api = Parts.find(log, ApiPicker.class, p -> true);
                api.pick(apis.get(1).id());
                log.refresh();
                save(log, 1024, 230, new File(out, theme + "log-api.png"));
                Parts.find(log, SearchField.class, s -> true).setText("nothing like this");
                save(log, 1024, 230, new File(out, theme + "log-none.png"));
                Parts.button(log, "Log").doClick(0);
                save(log, 1024, log.closedHeight(), new File(out, theme + "log-closed.png"));
            });
            lab.engine.close();
        }
        System.exit(0);
    }

    /** Moi mau mot hang: thuong, dua chuot vao, dang bat, nut chinh, bi tat. */
    private static Stack kit() {
        Stack s = new Stack();
        s.setOpaque(true);
        s.setBackground(Palette.now().bg());
        s.setBorder(Look.pad(14, 14, 14, 14));
        for (Tone t : Tone.values()) {
            FlatButton hover = new FlatButton("Hover", null).tone(t);
            hover.getModel().setRollover(true);
            FlatButton on = new FlatButton("Turned on", null).tone(t);
            on.on(true);
            FlatButton off = new FlatButton("Disabled", null).tone(t);
            off.setEnabled(false);
            s.put(Look.row(8, new FlatButton(t.name(), null).tone(t), hover, on, off, new FlatButton("Small", null).small().tone(t)), 6);
        }
        Picker<String> any = new Picker<String>(() -> { }).item("Any state", "").item("Failed or stopped", "x");
        Picker<String> one = new Picker<String>(() -> { }).item("Any state", "").item("Failed or stopped", "x");
        one.pick("x");
        SearchField empty = new SearchField("Search path or note", 12, null);
        SearchField full = new SearchField("Search path or note", 12, null);
        full.setText("orders");
        s.put(Look.row(8, any, one, empty, full), 12);
        Switch part = new Switch("part", false, v -> { });
        part.show(false, true);
        s.put(Look.row(12, new Switch("off", false, v -> { }), part, new Switch("on", true, v -> { }), new TabStrip(i -> { }, "APIs", "Scans", "Findings")), 12);
        for (double v : new double[]{0.4, 1}) {
            Bar bar = s.put(new Bar(10), 10);
            bar.show(v, false);
        }
        s.put(new Bar(10), 10).show(0.6, true);
        PickedBar none = new PickedBar(m -> { }, () -> { }, () -> { });
        PickedBar many = new PickedBar(m -> { }, () -> { }, () -> { });
        many.show(3, true);
        s.put(Look.row(20, none, many), 12);
        return s;
    }

    private static void save(JComponent c, int width, int height, File file) {
        JFrame frame = new JFrame();
        frame.setUndecorated(true);
        frame.setContentPane(c);
        frame.addNotify();
        frame.setSize(width, height > 0 ? height : ((WidthSized) c).heightFor(width));
        for (int i = 0; i < 4; i++) layout(frame);
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.paint(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", file);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        frame.dispose();
    }

    private static void layout(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            k.doLayout();
            for (Component x : k.getComponents()) layout(x);
        }
    }
}
