package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nguoi dung danh dau bao nham xong thi tuong ket qua da mat: no phai nam nguyen cho cu, va lay lai duoc bang mot lan bam. */
class RestoreTest {

    private Desk d;
    private Hand h;
    private ApiGrid grid;

    private interface Steps { void run(ApiEntry a, ApiEntry other); }

    private void open(Steps todo) throws Exception {
        try (Desk desk = new Desk(true, ScanKind.QUERY, ScanKind.HEADER, ScanKind.BODY)) {
            d = desk;
            ui(() -> {
                try (Hand hand = new Hand(d.tab, 1860, 1300)) {
                    h = hand;
                    settle();
                    grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                    ApiEntry a = d.apis.stream().filter(x -> grid.view.found.of(x) > 2).findFirst().orElseThrow();
                    todo.run(a, d.apis.stream().filter(x -> x != a).findFirst().orElseThrow());
                }
            });
        }
    }

    private void settle() {
        for (int i = 0; i < 2; i++) {
            Tick.of(d.tab);
            h.settle();
        }
    }

    private AbstractButton button(String text) { return Desk.find(d.tab, AbstractButton.class, x -> text.equals(x.getText()) && x.isShowing()); }

    private void press(String text) {
        AbstractButton b = button(text);
        h.click(b, new Point(b.getWidth() / 2, b.getHeight() / 2), 0, () -> Tick.of(d.tab));
        settle();
    }

    /** Bam vao giua khung r, tinh tu goc cua dong API. */
    private void click(ApiEntry a, Rectangle r) {
        Point c = grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)).getLocation();
        h.click(grid, new Point(c.x + r.x + Math.min(60, r.width / 2), c.y + r.y + r.height / 2), 0, () -> Tick.of(d.tab));
        settle();
    }

    private Rectangle line(int i) { return FoundCell.at(grid.view.cols, i, grid.view.plain()); }

    private Rectangle restore(int i) { return FoundCell.restoreAt(grid.view.cols, i, grid.view.plain()); }

    @Test
    void aFalsePositiveStaysInPlaceAndOneClickRestoresIt() throws Exception {
        open((a, other) -> {
            List<Finding> before = grid.view.lines(a).stream().map(FoundLine::find).toList();
            int count = grid.view.found.of(a);
            Finding f = before.get(0);
            click(a, line(0));
            assertSame(f, d.state.finding());
            int tall = grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)).height;
            Rectangle was = button("False positive").getBounds();
            int found = grid.view.cols.x(Col.FOUND);

            press("False positive");
            assertTrue(f.falsePositive());
            assertEquals(count - 1, grid.view.found.of(a));
            assertEquals(before, grid.view.lines(a).stream().map(FoundLine::find).toList(), "nothing moves");
            assertEquals(tall, grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)).height);
            assertEquals(was, button("Restore").getBounds(), "the same button, in the same place");
            assertTrue(Math.abs(found - grid.view.cols.x(Col.FOUND)) < 80, "columns stay about where they were");

            // bam nut tren dong cua mot API khac dang mo thi khong doi API dang mo
            d.state.select(other);
            settle();
            click(a, restore(0));
            assertFalse(f.falsePositive());
            assertEquals(count, grid.view.found.of(a));
            assertSame(other, d.state.api());

            d.state.undo.undo();
            settle();
            assertTrue(f.falsePositive());
            click(a, line(0));
            assertSame(f, d.state.finding());
            press("Restore");
            assertFalse(f.falsePositive());
        });
    }

    @Test
    void threeOrMoreFoldIntoOneLineThatOpens() throws Exception {
        open((a, other) -> {
            List<Finding> all = List.copyOf(grid.view.found.list(a));
            all.forEach(f -> f.falsePositive(true));
            d.state.select(other);
            settle();
            assertEquals(1, grid.view.lines(a).size());
            assertEquals(FoundLine.Kind.FOLD, grid.view.lines(a).get(0).kind());

            click(a, line(0));
            assertEquals(all.size() + 1, grid.view.lines(a).size());
            assertSame(other, d.state.api());
            Rectangle last = line(all.size());
            assertTrue(last.y + last.height <= grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)).height, "the row grew to fit");
            Finding f = grid.view.lines(a).get(1).find();
            click(a, restore(1));
            assertFalse(f.falsePositive());
        });
    }
}
