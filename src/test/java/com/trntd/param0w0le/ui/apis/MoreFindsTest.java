package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nguoi dung bam "2 more" ma khong thay gi hien ra: bam vao thi moi ket qua phai hien ngay trong o Found. */
class MoreFindsTest {

    private Desk d;
    private Hand h;
    private ApiGrid grid;
    private ApiEntry a;

    /** Moi buoc chay rieng, de viec hen lai sau cu bam kip xong truoc buoc sau. */
    private void with(int finds, int api, Runnable... steps) throws Exception {
        try (Desk desk = new Desk(false, ScanKind.QUERY)) {
            d = desk;
            a = d.apis.get(api);
            List<Finding> all = new ArrayList<>();
            for (int i = 0; i < finds; i++) all.add(Finding.draft(ScanKind.QUERY, "name" + i, "param").title("Hidden param").severity(Severity.MEDIUM).finish(900 + i, a));
            d.lab.engine.findings().restore(all);
            ui(() -> {
                h = new Hand(d.tab, 1860, 900);
                grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                settle();
            });
            try {
                for (Runnable s : steps) ui(s::run);
            } finally {
                ui(h::close);
            }
        }
    }

    private void settle() {
        for (int i = 0; i < 2; i++) {
            Tick.of(d.tab);
            h.settle();
        }
    }

    private Rectangle row() { return grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)); }

    private void click(int line) {
        Rectangle r = FoundCell.at(grid.view.cols, line, grid.view.plain());
        h.click(grid, new Point(r.x + 50, row().y + r.y + r.height / 2), 0, () -> Tick.of(d.tab));
        settle();
    }

    private List<String> names() { return grid.view.lines(a).stream().filter(l -> l.kind() == FoundLine.Kind.GOOD).map(l -> l.find().name()).toList(); }

    @Test
    void clickingMoreShowsEveryFindAndClickingAgainHidesThem() throws Exception {
        with(5, 2, () -> {
            ApiEntry other = d.apis.get(0);
            d.state.select(other);
            settle();
            int small = row().height;
            assertEquals(3, names().size());
            assertEquals(2, grid.view.lines(a).get(3).n());

            click(3);
            assertEquals(5, names().size(), "all of them are in the table");
            Rectangle last = FoundCell.at(grid.view.cols, 5, grid.view.plain());
            assertTrue(row().height >= last.y + last.height, "the row grew to fit");
            assertSame(other, d.state.api(), "looking at the list does not open another API");

            click(4);
            assertEquals("name4", d.state.finding().name(), "a find that was hidden can be opened");
            click(5);
            assertEquals(3, names().size());
            assertEquals(small, row().height);
            assertEquals("name4", d.state.finding().name(), "it stays open below");
        });
    }

    @Test
    void theLastRowScrollsUpToShowThem() throws Exception {
        with(12, 10, () -> {
            grid.see(grid.indexOf(a));
            settle();
            click(3);
        }, () -> {
            assertEquals(12, names().size());
            Rectangle seen = grid.getVisibleRect();
            assertTrue(seen.contains(row()), "row " + row() + " in " + seen);
        });
    }

    @Test
    void markingOneAsFalsePositiveKeepsItInTheOpenList() throws Exception {
        with(6, 2, () -> {
            click(3);
            click(4);
            Finding f = d.state.finding();
            f.falsePositive(true);
            d.state.refresh();
            settle();
            assertSame(f, grid.view.lines(a).get(4).find(), "nothing moves");
            assertEquals(FoundLine.Kind.WRONG, grid.view.lines(a).get(4).kind());
        });
    }
}
