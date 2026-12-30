package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.setup.SetupAway;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JTextField;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tao nhom truoc khi co API nao. Nhom trong chua thuoc host nao, API dau tien quyet dinh host cua no. */
class FreeGroupTest {

    private static final Service OTHER = new Service("other.test", 443, true);

    private static void with(BiConsumer<Desk, Hand> test) throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            Desk.ui(() -> {
                try (Hand h = new Hand(d.tab, 1600, 1000)) {
                    tick(d, h);
                    test.accept(d, h);
                }
            });
        }
    }

    private static void tick(Desk d, Hand h) {
        Tick.of(d.tab);
        h.settle();
    }

    private static ApiGrid grid(Desk d) { return Desk.find(d.tab, ApiGrid.class, g -> true); }

    private static void make(Desk d, Hand h, String name) {
        AbstractButton b = Desk.find(d.tab, AbstractButton.class, x -> "New group".equals(x.getText()) && x.isShowing());
        assertNotNull(b, "New group is always there");
        h.click(b, Hand.middle(b), 0, () -> tick(d, h));
        tick(d, h);
        JTextField box = Desk.find(grid(d), JTextField.class, t -> true);
        assertNotNull(box, "asks for its name");
        assertTrue(box.isShowing() && box.getWidth() > 60 && box.getHeight() > 10, "the name box can be seen");
        box.setText(name);
        box.postActionEvent();
        tick(d, h);
    }

    private static Exchange on(Service s, String target) { return new Exchange(Req.parse(s, "GET " + target + " HTTP/1.1\r\nHost: " + s.host() + "\r\n\r\n"), Resp.none()); }

    private static List<String> names(List<ApiGroup> all) { return all.stream().map(ApiGroup::name).toList(); }

    @Test
    void groupsCanBeMadeBeforeAnyApi() throws Exception {
        with((d, h) -> {
            d.lab.engine.remove(d.apis);
            tick(d, h);
            Groups groups = d.lab.engine.groups();
            make(d, h, "Login");
            make(d, h, "Orders");
            assertEquals(List.of("Login", "Orders"), names(groups.all()));
            assertTrue(grid(d).isShowing() && grid(d).lines().size() == 2, "both are on screen");

            ApiGroup login = groups.all().get(0);
            groups.add(List.of(on(OTHER, "/login")), List.of(), false, Into.group(login));
            tick(d, h);
            assertEquals("https://other.test", login.host());
            assertEquals(1, groups.members(login).size());
            assertEquals("https://other.test", d.state.host());
            assertEquals(3, grid(d).lines().size());

            // nhom da co host thi host khac khong thay nua, nhom con trong thi o dau cung thay
            assertEquals(List.of("Orders"), names(groups.on(Lab.SHOP.origin())));
            assertEquals(List.of("Login", "Orders"), names(groups.on("https://other.test")));
            groups.add(List.of(on(Lab.SHOP, "/login")), List.of(), false, Into.group(login));
            assertEquals(1, groups.members(login).size(), "one group, one host");
        });
    }

    /** Them vao nhom dang chay cung khong tu chay scan nao. Nut chinh cua nhom luc do la chon scan. */
    @Test
    void anApiAddedWithoutScansSendsNothingUntilYouChoose() throws Exception {
        with((d, h) -> {
            SetupAway.set();
            Groups groups = d.lab.engine.groups();
            ApiGroup going = groups.create(Lab.SHOP.origin(), "Going", d.apis.subList(0, 2));
            groups.start(going);
            ApiEntry late = groups.add(List.of(on(Lab.SHOP, "/late")), List.of(), false, Into.group(going)).added().get(0);
            assertTrue(late.jobs().isEmpty() && !late.active());

            ApiGroup bare = groups.create("", "Bare", List.of());
            groups.add(List.of(on(Lab.SHOP, "/one"), on(Lab.SHOP, "/two")), List.of(), false, Into.group(bare));
            tick(d, h);
            assertEquals(Go.NONE, GroupState.of(d.lab.engine, bare).go());
            ApiGrid g = grid(d);
            java.awt.Rectangle r = g.getCellBounds(g.indexOf(bare), g.indexOf(bare));
            h.click(g, new java.awt.Point(g.view.cols.x(Col.RUN) + 14, r.y + r.height / 2), 0, () -> tick(d, h));
            tick(d, h);
            assertTrue(d.state.setupOpen, "opens Set up scans for the whole group");
            assertEquals(groups.members(bare), d.state.chosen());
        });
    }

    /** Nhom trung ten nhung o host khac thi khong vao duoc, van ra nhom moi. */
    @Test
    void aNameInUseJoinsThatGroupOnlyWhenTheHostFits() throws Exception {
        with((d, h) -> {
            Groups groups = d.lab.engine.groups();
            ApiGroup login = groups.create(Lab.SHOP.origin(), "Login", d.apis.subList(0, 2));
            groups.add(List.of(on(OTHER, "/a")), List.of(), false, Into.fresh("login"));
            assertEquals(2, groups.all().size());
            groups.add(List.of(on(Lab.SHOP, "/new")), List.of(), false, Into.fresh("login"));
            assertEquals(3, groups.members(login).size());
            ApiGroup empty = groups.create("", "Orders", List.of());
            groups.add(List.of(on(OTHER, "/b"), on(Lab.SHOP, "/b")), List.of(), false, Into.fresh("Orders"));
            assertEquals("https://other.test", empty.host());
            assertEquals(4, groups.all().size(), "one group on each host");
            groups.add(List.of(on(OTHER, "/c")), List.of(), false, Into.fresh(""));
            assertEquals(5, groups.all().size(), "no name typed always makes a new one");
        });
    }

    @Test
    void undoTakesBackANewGroupWhenThereIsNoApi() throws Exception {
        with((d, h) -> {
            d.lab.engine.remove(d.apis);
            tick(d, h);
            make(d, h, "Login");
            d.state.undo.undo();
            assertEquals(List.of("Group 1"), names(d.lab.engine.groups().all()), "first the name");
            d.state.undo.undo();
            assertTrue(d.lab.engine.groups().all().isEmpty());
        });
    }

    /** Xoa het API cua mot host thi nhom khong bien mat, va dung lai duoc cho host khac. */
    @Test
    void aGroupThatRunsEmptyIsFreeAgain() throws Exception {
        with((d, h) -> {
            Groups groups = d.lab.engine.groups();
            ApiGroup g = groups.create(Lab.SHOP.origin(), "Login", d.apis.subList(0, 2));
            var gone = d.lab.engine.remove(d.apis);
            tick(d, h);
            assertEquals(List.of("Login"), names(groups.on("https://other.test")));
            assertTrue(grid(d).indexOf(g) >= 0, "still on screen");

            var before = groups.before();
            ApiEntry b = groups.add(List.of(on(OTHER, "/login")), List.of(), false, Into.group(g)).added().get(0);
            d.lab.engine.restore(gone);
            assertEquals(List.of(b), groups.members(g), "deleted APIs that come back don't mix two hosts");
            assertNull(groups.of(d.apis.get(0)));
            before.undo();
            assertEquals(Lab.SHOP.origin(), g.host());
            assertEquals(d.apis.subList(0, 2), groups.members(g));
        });
    }
}
