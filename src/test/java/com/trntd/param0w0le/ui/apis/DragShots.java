package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Shots;
import com.trntd.param0w0le.support.Stage;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;

import java.awt.Point;
import java.io.File;

/** Chup luc dang keo API, keo nhom, va luc sua ten nhom. Chay: gradlew snapshots -Pshots=apis.DragShots. */
public final class DragShots {

    private DragShots() { }

    public static void main(String[] args) throws Exception {
        // gap loi thi thoat ngay, khong thi cac luong nen giu chuong trinh treo mai
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            e.printStackTrace();
            System.exit(1);
        });
        File out = new File(args[0], "drag");
        out.mkdirs();
        for (boolean dark : new boolean[]{false, true}) {
            Shots.look(dark);
            Stage stage = new Stage();
            Desk.ui(() -> {
                UiState state = new UiState(stage.lab.engine, stage.lab.settings, DemoSite.burp(dark));
                MainTab tab = new MainTab(state);
                try (Hand h = new Hand(tab, 1860, 1000)) {
                    state.refresh();
                    h.settle();
                    state.refresh();
                    h.settle();
                    String name = dark ? "dark-" : "light-";
                    ApiGrid g = Desk.find(tab, ApiGrid.class, x -> true);
                    int first = java.util.stream.IntStream.range(1, g.lines().size()).filter(i -> g.lines().get(i) instanceof ApiLine.One o && !g.view.found.list(o.api()).isEmpty()
                            && g.lines().get(i - 1) instanceof ApiLine.Head).findFirst().orElse(1);
                    h.click(g, new Point(400, g.getCellBounds(first, first).y + 14), 0, () -> { });
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, name + "open.png"));
                    // mot cai bi danh dau bao nham, dang mo va khong mo
                    com.trntd.param0w0le.model.Finding wrong = state.finding();
                    wrong.falsePositive(true);
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, name + "wrong.png"));
                    state.select(g.view.found.list(state.api()).get(0));
                    state.refresh();
                    Shots.save(tab, 1860, 1000, new File(out, name + "wrong-other.png"));
                    // tu ba cai tro len thi gom vao mot dong
                    java.util.List<com.trntd.param0w0le.model.Finding> three = java.util.List.copyOf(g.view.found.list(state.api()));
                    three.forEach(x -> x.falsePositive(true));
                    state.table.wrongOpen.add(state.api().id());
                    stage.apis.get(6).tag().mark(com.trntd.param0w0le.model.Mark.YELLOW);
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1500, 1000, new File(out, name + "wrong-fold.png"));
                    three.forEach(x -> x.falsePositive(false));
                    state.table.wrongOpen.clear();
                    stage.apis.get(6).tag().mark(com.trntd.param0w0le.model.Mark.NONE);
                    wrong.falsePositive(false);
                    ApiFilters f = state.table.filters;
                    f.states.add(Tally.Part.IDLE);
                    f.states.add(Tally.Part.FAIL);
                    f.flip(com.trntd.param0w0le.model.Severity.LOW);
                    state.ticked.set(stage.apis.subList(4, 6), true);
                    state.refresh();
                    Shots.save(tab, 1440, 1000, new File(out, name + "filter.png"));
                    Shots.save(tab, 1860, 1000, new File(out, name + "filter-wide.png"));
                    f.clear();
                    state.ticked.set(stage.apis, false);
                    state.refresh();
                }
                try (Hand h = new Hand(tab, 1500, 1000)) {
                    String name = dark ? "dark-" : "light-";
                    ApiGrid g = Desk.find(tab, ApiGrid.class, x -> true);
                    int from = g.indexOf(stage.apis.get(1));
                    int to = g.indexOf(stage.apis.get(9));
                    h.press(g, new Point(300, g.getCellBounds(from, from).y + 14));
                    Point p = g.getCellBounds(to, to).getLocation();
                    h.drag(g, new Point(p.x + 300, p.y + 60));
                    h.drag(g, new Point(p.x + 300, p.y + 4));
                    Shots.save(tab, 1500, 1000, new File(out, name + "api.png"));
                    Hand.key(g, "ESCAPE");
                    h.release();
                    Shots.save(new com.trntd.param0w0le.ui.add.AddDialog(tab, state, state.engine.groups().of(stage.apis.get(8))).getRootPane(), 900, 720, new File(out, name + "add.png"));
                    g.editor.open(state.engine.groups().of(stage.apis.get(8)));
                    Shots.save(tab, 1500, 1000, new File(out, name + "rename.png"));
                    g.editor.close(false);
                    // cua so hep: nut Restore van phai du cho
                    com.trntd.param0w0le.model.ApiEntry two = stage.apis.stream().filter(x -> g.view.found.of(x) == 3).findFirst().orElseThrow();
                    com.trntd.param0w0le.model.Finding gone = g.view.found.list(two).get(1);
                    gone.falsePositive(true);
                    two.tag().mark(com.trntd.param0w0le.model.Mark.YELLOW);
                    state.refresh();
                    h.settle();
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1500, 1000, new File(out, name + "wrong-narrow.png"));
                    gone.falsePositive(false);
                    two.tag().mark(com.trntd.param0w0le.model.Mark.NONE);
                }
                // chup xong thi giao dien da roi cua so cu, phai mo cua so moi moi keo tiep duoc
                try (Hand h = new Hand(tab, 1500, 1000)) {
                    ApiGrid g = Desk.find(tab, ApiGrid.class, x -> true);
                    state.engine.groups().create(state.host(), "Orders", java.util.List.of());
                    state.engine.groups().create(state.host(), "Login", java.util.List.of());
                    java.util.List<com.trntd.param0w0le.model.ApiGroup> all = state.engine.groups().on(state.host());
                    all.forEach(x -> state.table.folded.add(x));
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, (dark ? "dark-" : "light-") + "empty-groups.png"));
                    state.table.folded.clear();
                    Shots.save(new com.trntd.param0w0le.ui.add.QuickGroup("GET https://www.shop.test/v2/orders/5531/items", all, x -> state.engine.groups().members(x).size(), all.get(1), i -> { }, () -> { }),
                            460, 360, new File(out, (dark ? "dark-" : "light-") + "quick.png"));
                }
                try (Hand h = new Hand(tab, 1860, 1000)) {
                    java.util.List<com.trntd.param0w0le.model.ApiGroup> had = java.util.List.copyOf(state.engine.groups().all());
                    var before = state.engine.groups().before();
                    had.forEach(state.engine.groups()::cut);
                    var gone = state.engine.remove(state.engine.apis());
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, (dark ? "dark-" : "light-") + "nothing.png"));
                    for (String n : new String[]{"Login", "Orders", "Payment"}) state.engine.groups().create("", n, java.util.List.of());
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, (dark ? "dark-" : "light-") + "planned.png"));
                    state.engine.groups().add(gone.apis().subList(0, 3).stream().map(com.trntd.param0w0le.model.ApiEntry::base).toList(), java.util.List.of(), false,
                            com.trntd.param0w0le.engine.Into.group(state.engine.groups().all().get(0)));
                    state.refresh();
                    h.settle();
                    Shots.save(tab, 1860, 1000, new File(out, (dark ? "dark-" : "light-") + "bare.png"));
                    state.engine.remove(state.engine.apis());
                    state.engine.restore(gone);
                    before.undo();
                    state.refresh();
                }
                try (Hand h = new Hand(tab, 1500, 1000)) {
                    ApiGrid g = Desk.find(tab, ApiGrid.class, x -> true);
                    java.util.List.copyOf(state.engine.groups().all()).forEach(state.engine.groups()::drop);
                    state.refresh();
                    h.settle();
                    g.scrollRectToVisible(new java.awt.Rectangle(0, 0, 1, 1));
                    h.settle();
                    Point a = g.getCellBounds(3, 3).getLocation();
                    Point b = g.getCellBounds(1, 1).getLocation();
                    h.press(g, new Point(10, a.y + 14));
                    h.drag(g, new Point(300, a.y + 4));
                    h.drag(g, new Point(300, b.y + 14));
                    Shots.save(tab, 1500, 1000, new File(out, (dark ? "dark-" : "light-") + "nogroup.png"));
                    Hand.key(g, "ESCAPE");
                    h.release();
                }
                tab.close();
            });
            stage.lab.engine.close();
        }
        System.exit(0);
    }
}
