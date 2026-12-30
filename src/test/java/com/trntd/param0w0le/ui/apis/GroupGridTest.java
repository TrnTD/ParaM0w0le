package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.Bug;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static com.trntd.param0w0le.support.Desk.button;
import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Keo tha va bam vao nhom bang chuot that, giua luc keo luon co mot nhip ve lai. */
class GroupGridTest {

    private static final int PATH = 200;

    private Desk d;
    private Hand h;
    private ApiGrid grid;
    private Groups groups;
    private ApiGroup flow;
    private ApiGroup account;

    /** Checkout flow: 0, 1, 2. Account: 3, 4. Con lai khong o nhom nao, tru khi all = true. */
    private void with(boolean all, Runnable test) throws Exception {
        try (Desk desk = new Desk(false, ScanKind.QUERY)) {
            d = desk;
            groups = d.lab.engine.groups();
            flow = groups.create(Lab.SHOP.origin(), "Checkout flow", pick(0, 1, 2));
            account = groups.create(Lab.SHOP.origin(), "Account", pick(3, 4));
            if (all) d.lab.engine.remove(d.apis.subList(5, 11));
            ui(() -> {
                try (Hand hand = new Hand(d.tab, 1860, 1300)) {
                    h = hand;
                    grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                    tick();
                    tick();
                    test.run();
                }
            });
        }
    }

    /** Hai Medium va mot Info thi khong duoc hien thanh ba Medium. */
    @Test
    void theGroupRowCountsEachLevelOnItsOwn() throws Exception {
        with(false, () -> {
            Severity[] levels = {Severity.INFO, Severity.MEDIUM, Severity.MEDIUM};
            for (int i = 0; i < 3; i++) d.lab.engine.findings().restore(List.of(Finding.draft(ScanKind.QUERY, "p" + i, "param").title("x").severity(levels[i]).finish(900 + i, d.apis.get(i))));
            tick();
            assertEquals("{MEDIUM=2, INFO=1}", grid.view.found.levels(pick(0, 1, 2)).toString());
            assertEquals("{}", grid.view.found.levels(pick(3, 4)).toString());
            Rectangle r = grid.getCellBounds(grid.indexOf(flow), grid.indexOf(flow));
            BufferedImage i = new BufferedImage(grid.getWidth(), r.y + r.height, BufferedImage.TYPE_INT_RGB);
            grid.paint(i.createGraphics());
            Set<Integer> seen = new HashSet<>();
            for (int x = grid.view.cols.x(Col.FOUND); x < grid.view.cols.end(Col.FOUND); x++) for (int y = r.y; y < r.y + r.height; y++) seen.add(i.getRGB(x, y));
            assertTrue(seen.contains(Bug.color(Severity.MEDIUM).getRGB()) && seen.contains(Bug.color(Severity.INFO).getRGB()));
            assertFalse(seen.contains(Bug.color(Severity.HIGH).getRGB()));
        });
    }

    private void tick() {
        Tick.of(d.tab);
        h.settle();
    }

    private List<ApiEntry> pick(int... i) { return IntStream.of(i).mapToObj(d.apis::get).toList(); }

    /** part: 0 la mep tren cua dong, 1 la mep duoi. */
    private Point at(int row, double part) {
        Rectangle r = grid.getCellBounds(row, row);
        return new Point(PATH, (int) (r.y + 2 + (r.height - 4) * part));
    }

    private Point at(ApiEntry a, double part) { return at(grid.indexOf(a), part); }

    /** Vao giua dai nen cua nhom, tranh khoang trong phia tren no. */
    private Point at(ApiGroup g) { return at(grid.indexOf(g), 0.7); }

    private void drag(Point from, Point to) {
        h.press(grid, from);
        tick();
        h.drag(grid, new Point(from.x + 2, from.y + 8));
        tick();
        h.drag(grid, to);
        tick();
        h.release();
        tick();
    }

    private void click(Point p) {
        h.click(grid, p, 0, this::tick);
        tick();
    }

    @Test
    void dragChangesTheOrderInAGroup() throws Exception {
        with(false, () -> {
            drag(at(d.apis.get(2), 0.5), at(d.apis.get(0), 0.1));
            assertEquals(pick(2, 0, 1), groups.members(flow));
            drag(at(d.apis.get(2), 0.5), at(d.apis.get(1), 0.9));
            assertEquals(pick(0, 1, 2), groups.members(flow));
            Hand.key(grid, "control Z");
            tick();
            assertEquals(pick(2, 0, 1), groups.members(flow));
        });
    }

    @Test
    void dragMovesApisBetweenGroupsAndOut() throws Exception {
        with(false, () -> {
            drag(at(d.apis.get(6), 0.5), at(d.apis.get(4), 0.1));
            assertEquals(pick(3, 6, 4), groups.members(account));
            drag(at(d.apis.get(0), 0.5), at(account));
            assertTrue(groups.members(account).contains(d.apis.get(0)));
            drag(at(d.apis.get(3), 0.5), at((ApiGroup) null));
            assertNull(groups.of(d.apis.get(3)));
            assertTrue(d.lab.engine.apis().contains(d.apis.get(3)));
        });
    }

    /** Nguoi dung chua co nhom nao, keo thi khong co gi xay ra nen tuong chua lam keo tha. */
    @Test
    void withNoGroupsDroppingOneApiOnAnotherMakesAGroup() throws Exception {
        with(false, () -> {
            groups.drop(flow);
            groups.drop(account);
            tick();
            assertTrue(groups.all().isEmpty());
            drag(at(d.apis.get(4), 0.5), at(d.apis.get(1), 0.5));
            ApiGroup made = groups.all().get(0);
            assertEquals(pick(1, 4), groups.members(made));
            assertNotNull(Desk.find(grid, JTextField.class, t -> t.getText().equals(made.name())), "asks for a name at once");
            grid.editor.close(true);
            Hand.key(grid, "control Z");
            tick();
            assertTrue(groups.all().isEmpty());
        });
    }

    @Test
    void theGripAndTheFoundColumnCanBeDraggedToo() throws Exception {
        with(false, () -> {
            for (int x : new int[]{8, grid.view.cols.x(Col.FOUND) + 60}) {
                Point from = at(d.apis.get(2), 0.5);
                drag(new Point(x, from.y), at(d.apis.get(0), 0.1));
                assertEquals(pick(2, 0, 1), groups.members(flow));
                Hand.key(grid, "control Z");
                tick();
            }
        });
    }

    @Test
    void tickedApisMoveTogether() throws Exception {
        with(false, () -> {
            for (int i : new int[]{8, 5}) click(new Point(30, at(d.apis.get(i), 0.5).y));
            drag(at(d.apis.get(5), 0.5), at(d.apis.get(1), 0.1));
            assertEquals(pick(0, 8, 5, 1, 2), groups.members(flow), "in the order they were ticked");
            assertTrue(d.state.ticked.of(d.apis).isEmpty());
        });
    }

    @Test
    void aDropZoneAppearsWhenEveryApiIsInAGroup() throws Exception {
        with(true, () -> {
            Point from = at(d.apis.get(1), 0.5);
            h.press(grid, from);
            h.drag(grid, new Point(from.x, from.y + 20));
            tick();
            int last = grid.lines().size() - 1;
            assertTrue(grid.lines().get(last) instanceof ApiLine.Drop);
            h.drag(grid, at(last, 0.6));
            tick();
            h.release();
            tick();
            assertNull(groups.of(d.apis.get(1)));
        });
    }

    @Test
    void escapeCancelsADragAndASmallMoveIsAClick() throws Exception {
        with(false, () -> {
            Point from = at(d.apis.get(2), 0.5);
            h.press(grid, from);
            h.drag(grid, at(d.apis.get(0), 0.1));
            tick();
            Hand.key(grid, "ESCAPE");
            h.release();
            tick();
            assertEquals(pick(0, 1, 2), groups.members(flow));
            h.press(grid, from);
            h.drag(grid, new Point(from.x + 2, from.y + 1));
            h.release();
            tick();
            assertEquals(pick(0, 1, 2), groups.members(flow));
            assertSame(d.apis.get(2), d.state.api());
        });
    }

    @Test
    void wholeGroupsCanBeDraggedAndFolded() throws Exception {
        with(false, () -> {
            drag(at(account), at(flow));
            assertEquals(List.of(account, flow), groups.on(Lab.SHOP.origin()));
            click(at(flow));
            assertEquals(-1, grid.indexOf(d.apis.get(0)));
            assertTrue(grid.shown().contains(d.apis.get(0)));
            click(at(flow));
            assertTrue(grid.indexOf(d.apis.get(0)) > 0);
        });
    }

    @Test
    void groupThemMakesAGroupInTickOrderAndAsksItsName() throws Exception {
        with(false, () -> {
            for (int i : new int[]{8, 5, 0}) click(new Point(30, at(d.apis.get(i), 0.5).y));
            AbstractButton b = button(d.tab, "Group them");
            h.settle();
            h.click(b, Hand.middle(b), 0, this::tick);
            tick();
            ApiGroup made = groups.of(d.apis.get(8));
            assertEquals(pick(8, 5, 0), groups.members(made));
            JTextField name = Desk.find(grid, JTextField.class, t -> true);
            assertNotNull(name);
            assertEquals("Group 1", name.getText());
            name.setText("Paying");
            name.postActionEvent();
            assertEquals("Paying", made.name());
            assertFalse(grid.editor.open());
            Hand.key(grid, "control Z");
            Hand.key(grid, "control Z");
            tick();
            assertNull(groups.of(d.apis.get(8)));
            assertSame(flow, groups.of(d.apis.get(0)));
        });
    }

    @Test
    void newGroupStartsEmptyAndTakesApisDraggedIntoIt() throws Exception {
        with(false, () -> {
            AbstractButton b = button(d.tab, "New group");
            h.click(b, Hand.middle(b), 0, this::tick);
            tick();
            ApiGroup made = groups.all().get(2);
            JTextField name = Desk.find(grid, JTextField.class, t -> true);
            name.setText("Orders");
            name.postActionEvent();
            tick();
            assertEquals("Orders", made.name());
            assertTrue(grid.indexOf(made) > 0, "shown while empty");
            // bam moi cho tren dong nhom trong deu khong duoc loi
            Rectangle r = grid.getCellBounds(grid.indexOf(made), grid.indexOf(made));
            for (int x : new int[]{8, 30, 60, 600, grid.view.cols.setupAt()}) click(new Point(x, r.y + r.height - 20));
            drag(at(d.apis.get(6), 0.5), at(made));
            assertEquals(pick(6), groups.members(made));
            drag(at(d.apis.get(6), 0.5), at(flow));
            assertTrue(grid.indexOf(made) > 0, "stays when its last API is dragged out");
            Hand.key(grid, "control Z");
            Hand.key(grid, "control Z");
            Hand.key(grid, "control Z");
            Hand.key(grid, "control Z");
            tick();
            assertEquals(List.of(flow, account), groups.all());
        });
    }

    @Test
    void theMenuRunsStopsAndRemovesAGroup() throws Exception {
        with(false, () -> {
            GroupActions act = new GroupActions(d.state, new ApiActions(d.state, d.tab), new com.trntd.param0w0le.ui.setup.Setup(d.state, q -> true));
            GroupMenu menu = new GroupMenu(d.state, act, g -> { }, grid::shown);
            act.stop(account);
            tick();
            assertEquals(JobState.READY, d.apis.get(3).jobs().get(0).state());
            click(new Point(grid.view.cols.runAt() + 8, at(account).y));
            assertEquals(JobState.WAITING, d.apis.get(3).jobs().get(0).state());
            item(menu, "All at once");
            assertEquals(ApiGroup.Mode.ALL, account.mode());
            item(menu, "Ungroup");
            assertNull(groups.of(d.apis.get(3)));
            Hand.key(grid, "control Z");
            tick();
            assertSame(account, groups.of(d.apis.get(3)));
            item(menu, "Remove the group and its 2 APIs");
            assertEquals(9, d.lab.engine.apis().size());
            assertEquals(List.of(flow), groups.all());
            Hand.key(grid, "control Z");
            tick();
            assertEquals(pick(3, 4), groups.members(account));
        });
    }

    private void item(GroupMenu menu, String text) {
        JPopupMenu m = new JPopupMenu();
        menu.items(account).forEach(m::add);
        Desk.button(m, text).doClick(0);
        tick();
    }
}
