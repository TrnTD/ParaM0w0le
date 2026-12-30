package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;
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
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Chup them cac trang thai cua tab Findings va Settings: danh dau, ghi chu, loc, nhap sai. Tham so: thu muc luu anh. */
public final class FindingShots {

    private FindingShots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        for (String k : List.of("Label", "Button", "MenuItem", "TextField", "TextArea", "Table")) UIManager.put(k + ".font", new Font("Segoe UI", Font.PLAIN, 13));
        for (boolean dark : new boolean[]{false, true}) {
            try {
                UIManager.setLookAndFeel("com.formdev.flatlaf.Flat" + (dark ? "Dark" : "Light") + "Laf");
            } catch (ClassNotFoundException e) {
                // khong co FlatLaf thi dung giao dien mac dinh cua Java
            }
            Lab lab = new Lab(DemoSite.site()).words("debug", "isAdmin", "x-forwarded-host", "admin", "test");
            lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY, ScanKind.HEADER, ScanKind.BODY));
            lab.engine.start();
            lab.await();
            Finding big = big(lab);
            String theme = dark ? "dark" : "light";
            JFrame frame = new JFrame();
            MainTab[] tab = new MainTab[1];
            SwingUtilities.invokeAndWait(() -> {
                for (Finding f : lab.engine.findings().all()) {
                    if (f.name().equals("debug")) f.tag().mark(Mark.YELLOW);
                    if (f.name().equals("x-forwarded-host")) f.tag().note("Ask the owner before trying the cache");
                    if (f.name().equals("isAdmin")) f.falsePositive(true);
                }
                UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(dark));
                tab[0] = new MainTab(state);
                frame.setUndecorated(true);
                frame.setContentPane(tab[0]);
                for (int[] size : new int[][]{{1440, 860}, {1024, 640}}) {
                    String at = theme + "-" + size[0];
                    frame.setSize(size[0], size[1]);
                    frame.addNotify();
                    state.go(UiState.View.FINDINGS);
                    lab.engine.findings().remove(List.of(big));
                    lab.engine.findings().restore(List.of(big));
                    state.select(big);
                    all(frame, AbstractButton.class, b -> b.getText().equals("Compare")).doClick(0);
                    all(frame, AbstractButton.class, b -> b.getText().equals("Next change")).doClick(0);
                    save(frame, new File(out, at + "-changes.png"));
                    state.select(find(lab, "x-forwarded-host"));
                    save(frame, new File(out, at + "-note.png"));
                    all(frame, AbstractButton.class, b -> b.getText().startsWith("Show false")).doClick(0);
                    all(frame, JTable.class, t -> t.getColumnName(0).equals("Name")).selectAll();
                    state.refresh();
                    save(frame, new File(out, at + "-many.png"));
                    state.select(find(lab, "isAdmin"));
                    save(frame, new File(out, at + "-wrong.png"));
                    all(frame, AbstractButton.class, b -> b.getText().startsWith("Show false")).doClick(0);
                    all(frame, JTextField.class, t -> t.getAccessibleContext().getAccessibleName().startsWith("Search name")).setText("nothing like this");
                    save(frame, new File(out, at + "-none.png"));
                    all(frame, AbstractButton.class, b -> b.getText().equals("Clear filters")).doClick(0);
                    ApiPicker api = all(frame, ApiPicker.class, p -> true);
                    state.select(find(lab, "debug"));
                    frame.setSize(size[0], 1500);
                    save(frame, new File(out, at + "-group.png"));
                    api.pick(find(lab, "debug").apiId());
                    // bo loc chi chay khi co nguoi bam, nen bam qua lai mot nut khac
                    all(frame, AbstractButton.class, b -> b.getText().startsWith("Show false")).doClick(0);
                    all(frame, AbstractButton.class, b -> b.getText().startsWith("Show false")).doClick(0);
                    save(frame, new File(out, at + "-api.png"));
                    frame.setSize(size[0], size[1]);
                    all(frame, AbstractButton.class, b -> b.getText().equals("Clear filters")).doClick(0);
                    lab.settings.set(ScanKind.HEADER, "max bucketsize", 512);
                    lab.settings.set(null, "custom wordlist path", "C:\\lists\\missing.txt");
                    state.go(UiState.View.SETTINGS);
                    type(frame, "Threads", "500");
                    save(frame, new File(out, at + "-settings.png"));
                }
                all(frame, AbstractButton.class, b -> b.getText().startsWith("Changed only")).doClick(0);
            });
            Thread.sleep(200);
            SwingUtilities.invokeAndWait(() -> {
                save(frame, new File(out, theme + "-1024-changed.png"));
                tab[0].close();
                frame.dispose();
            });
            lab.engine.close();
        }
        System.exit(0);
    }

    /** JSON mot dong, hai cho khac, hai bang chung. */
    private static Finding big(Lab lab) {
        String body = "{" + IntStream.range(0, 60).mapToObj(i -> "\"field" + i + "\":\"value " + i + "\"").collect(Collectors.joining(",")) + "}";
        Exchange normal = new Exchange(Lab.get("/v2/orders"), Resp.parse(FakeSite.json(body), 21));
        Exchange with = new Exchange(Lab.get("/v2/orders?trace=zwrtxqva"), Resp.parse(FakeSite.json(body.replace("value 7\"", "zwrtxqva\"").replace("value 44", "none")), 48));
        return Finding.draft(ScanKind.UNKEYED, "trace", "query param").severity(Severity.HIGH).title("Cache poisoning").summary("The cache ignores this param and keeps your value.")
                .marker("zwrtxqva").normal(normal).evidence("Request without the value", with).evidence("Request that filled the cache", with)
                .good("The value stayed in the page after the param was removed").good("The difference stayed the same after 5 tries").bad("Couldn't get the value into a cached page")
                .finish(9_000, lab.engine.apis().get(0));
    }

    private static Finding find(Lab lab, String name) {
        return lab.engine.findings().all().stream().filter(f -> f.name().equals(name)).findFirst().orElseThrow();
    }

    private static void type(Container in, String label, String text) {
        JTextField f = all(in, JTextField.class, t -> label.equals(t.getAccessibleContext().getAccessibleName()));
        f.setText(text);
        f.postActionEvent();
    }

    private static <T extends Component> T all(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (!c.isVisible()) continue;
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            T t = c instanceof Container k ? all(k, type, ok) : null;
            if (t != null) return t;
        }
        return null;
    }

    private static void save(JFrame frame, File file) {
        // cua so khong hien nen phai tu xep lai, vai lan vi chieu cao phu thuoc chieu rong
        for (int i = 0; i < 4; i++) layout(frame);
        BufferedImage img = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        frame.getContentPane().paint(g);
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
