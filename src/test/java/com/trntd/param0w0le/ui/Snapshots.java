package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Shots;
import com.trntd.param0w0le.support.Stage;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.settings.SpeedPanel;
import com.trntd.param0w0le.ui.setup.Setup;
import com.trntd.param0w0le.ui.setup.SetupPanel;

import javax.swing.JFrame;
import java.io.File;
import java.util.List;

/**
 * Chup moi man hinh ra anh PNG, khong hien cua so. Chay: gradlew snapshots.
 * Dung khi sua giao dien, de xem nhanh ma khong can nap vao Burp.
 */
public final class Snapshots {

    private Snapshots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        try {
            for (boolean dark : new boolean[]{false, true}) shoot(out, dark);
        } catch (Exception | Error e) {
            // luong giao dien van song nen khong tu thoat
            e.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static void shoot(File out, boolean dark) throws Exception {
        Shots.look(dark);
        String theme = dark ? "dark-" : "light-";
        Stage stage = new Stage();
        List<ApiEntry> a = stage.apis;
        Desk.ui(() -> {
            UiState state = new UiState(stage.lab.engine, stage.lab.settings, DemoSite.burp(dark));
            MainTab tab = new MainTab(state);
            JFrame frame = new JFrame();
            frame.setUndecorated(true);
            frame.setContentPane(tab);
            Finding poison = stage.lab.engine.findings().of(a.get(0).id()).stream().filter(f -> f.kind() == ScanKind.UNKEYED).findFirst().orElseThrow();
            for (int[] size : new int[][]{{1860, 980}, {1440, 860}, {1024, 640}}) {
                frame.setSize(size[0], size[1]);
                frame.addNotify();
                frame.validate();
                state.refresh();
                state.open(poison);
                Shots.save(frame, new File(out, theme + size[0] + "-apis.png"));
                Desk.button(Desk.find(tab, com.trntd.param0w0le.ui.apis.ApisView.class, v -> true), "Compare").doClick(0);
                Shots.save(frame, new File(out, theme + size[0] + "-compare.png"));
                for (UiState.View v : List.of(UiState.View.FINDINGS, UiState.View.LOGGER, UiState.View.SETTINGS)) {
                    state.go(v);
                    Shots.save(frame, new File(out, theme + size[0] + "-" + v.name().toLowerCase() + ".png"));
                }
            }
            state.go(UiState.View.APIS);
            frame.setSize(1860, 980);
            state.showOriginal();
            Shots.save(frame, new File(out, theme + "original.png"));
            Setup act = new Setup(state, q -> true);
            state.select(a.get(4));
            state.kind = ScanKind.COOKIE;
            setup(state, act, new File(out, theme + "setup.png"));
            state.select(a.get(0));
            setup(state, act, new File(out, theme + "setup-running.png"));
            state.ticked.set(a.subList(1, 9), true);
            state.refresh();
            Shots.save(frame, new File(out, theme + "many.png"));
            setup(state, act, new File(out, theme + "setup-many.png"));
            state.ticked.clear();
            state.select(a.get(8));
            state.showOriginal();
            com.trntd.param0w0le.support.TextEditor typing = Desk.find(tab, com.trntd.param0w0le.support.TextEditor.class, x -> true);
            typing.insert("Cookie: session=new\n", typing.getText().indexOf("\n") + 1);
            state.refresh();
            Shots.save(frame, new File(out, theme + "edit.png"));
            typing.setText("hello");
            Desk.button(tab, "Save").doClick(0);
            Shots.save(frame, new File(out, theme + "edit-wrong.png"));
            Desk.button(tab, "Cancel").doClick(0);
            state.host(a.get(11).req().service().origin());
            state.select(a.get(11));
            Shots.save(frame, new File(out, theme + "unscanned.png"));
            Desk.find(tab, SearchField.class, s -> "Search path or note".equals(s.getAccessibleContext().getAccessibleName())).setText("zzz");
            Shots.save(frame, new File(out, theme + "nomatch.png"));
            Shots.save(new SpeedPanel(state), 440, 420, new File(out, theme + "speed.png"));
            stage.lab.engine.remove(List.copyOf(stage.lab.engine.apis()));
            state.refresh();
            Shots.save(frame, new File(out, theme + "empty.png"));
            tab.close();
            frame.dispose();
        });
        stage.lab.engine.close();
    }

    private static void setup(UiState state, Setup act, File file) {
        SetupPanel p = new SetupPanel(state, act, b -> { }, () -> { });
        p.refresh();
        Shots.save(p, 1180, 640, file);
    }
}
