package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.ToneTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JMenuItem;
import java.awt.Color;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chay, tam dung, dung han deu nam o cot Run, hai nut khong bao gio doi cho. Bam bang chuot that, giua luc bam co mot nhip ve lai. */
class RunColumnTest {

    private Desk d;
    private Hand h;
    private ApiGrid grid;

    @AfterEach
    void light() { Palette.dark(false); }

    private void with(int width, Runnable test) throws Exception {
        try (Desk desk = new Desk(false, ScanKind.QUERY)) {
            d = desk;
            ui(() -> {
                try (Hand hand = new Hand(d.tab, width, 1300)) {
                    h = hand;
                    grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                    tick();
                    tick();
                    test.run();
                }
            });
        }
    }

    private void tick() {
        Tick.of(d.tab);
        h.settle();
    }

    private Rectangle button(int row, Spot.What what) {
        Rectangle r = grid.getCellBounds(row, row);
        for (int y = r.y; y < r.y + r.height; y++) {
            for (int x = grid.view.cols.runAt() - 60; x < grid.getWidth(); x += 3) {
                if (grid.spotAt(new Point(x, y)).what() == what) return new Rectangle(x, y + 8, 1, 1);
            }
        }
        throw new AssertionError(what + " is not on row " + row);
    }

    private void press(int row, Spot.What what) {
        h.click(grid, button(row, what).getLocation(), 0, this::tick);
        tick();
    }

    private void press(ApiEntry a, Spot.What what) { press(grid.indexOf(a), what); }

    private static JobState state(ApiEntry a) { return a.jobs().get(0).state(); }

    @Test
    void oneRowPausesResumesStopsAndTriesAgainWithoutOpeningIt() throws Exception {
        with(1860, () -> {
            ApiEntry a = d.apis.get(3);
            ApiEntry open = d.state.api();
            assertSame(Go.PAUSE, Go.of(a));
            press(a, Spot.What.GO);
            assertTrue(a.paused());
            press(a, Spot.What.GO);
            assertFalse(a.paused());
            press(a, Spot.What.STOP);
            assertEquals(JobState.READY, state(a));
            press(a, Spot.What.OFF);
            press(a, Spot.What.GO);
            assertEquals(JobState.WAITING, state(a));
            a.jobs().get(0).finish(JobState.FAILED, "No answer");
            a.put(ScanJob.ready(ScanKind.HEADER));
            tick();
            assertSame(Go.RETRY, Go.of(a));
            press(a, Spot.What.GO);
            assertTrue(a.jobs().stream().allMatch(j -> j.state() == JobState.WAITING), "the failed one and the one that had not run");
            for (ScanJob j : List.copyOf(a.jobs())) j.finish(JobState.DONE, "");
            tick();
            assertSame(Go.AGAIN, Go.of(a));
            press(a, Spot.What.GO);
            assertTrue(a.jobs().stream().allMatch(j -> j.state() == JobState.WAITING));
            assertSame(open, d.state.api());
        });
    }

    @Test
    void aTickedRowWorksOnAllTickedOnesAndOthersOnlyOnThemselves() throws Exception {
        with(1860, () -> {
            for (int i : new int[]{1, 2}) d.state.ticked.set(d.apis.get(i), true);
            tick();
            press(d.apis.get(4), Spot.What.GO);
            assertTrue(d.apis.get(4).paused());
            assertFalse(d.apis.get(1).paused());
            assertEquals(2, d.state.ticked.of(d.apis).size());
            press(d.apis.get(1), Spot.What.GO);
            assertTrue(d.apis.get(1).paused() && d.apis.get(2).paused());
            press(d.apis.get(2), Spot.What.STOP);
            assertEquals(JobState.READY, state(d.apis.get(1)));
            assertEquals(JobState.READY, state(d.apis.get(2)));
            assertEquals(JobState.WAITING, state(d.apis.get(4)));
            assertTrue(grid.view.runs.tip(d.apis.get(1)).startsWith("Start the 2 ticked APIs"));
        });
    }

    @Test
    void aGroupHasTheSameButtonsInTheSamePlace() throws Exception {
        for (int width : new int[]{1000, 1200, 1860}) with(width, () -> {
            ApiGroup g = d.lab.engine.groups().create(Lab.SHOP.origin(), "Checkout flow", d.apis.subList(0, 3));
            tick();
            tick();
            int head = grid.indexOf(g);
            ApiCols c = grid.view.cols;
            for (Spot.What w : List.of(Spot.What.GO, Spot.What.STOP, Spot.What.SETUP)) assertEquals(button(head, w).x, button(head + 1, w).x);
            Rectangle more = RowButtons.at(c, Spot.What.MENU, 20);
            assertTrue(!c.has(Col.SENT) || more.x >= c.end(Col.SENT) - ApiCols.GAP, "the menu button does not cover the number of requests");
            assertTrue(c.end(Col.SETUP) <= grid.getWidth());
            Rectangle first = button(head, Spot.What.GO);
            press(head, Spot.What.GO);
            assertTrue(d.apis.subList(0, 3).stream().allMatch(a -> !a.active() || a.paused()));
            press(head, Spot.What.STOP);
            assertTrue(d.apis.subList(0, 3).stream().noneMatch(ApiEntry::active));
            press(head, Spot.What.GO);
            assertTrue(d.apis.subList(0, 3).stream().allMatch(ApiEntry::active));
            assertEquals(first, button(head, Spot.What.GO));
        });
    }

    @Test
    void theRightClickMenuHasNoRunButtons() throws Exception {
        with(1860, () -> {
            h.rightClick(grid, new Point(300, grid.getCellBounds(1, 1).y + 14), this::tick);
            assertNotNull(h.menu());
            List<String> all = new ArrayList<>();
            for (Component c : h.menu().getComponents()) if (c instanceof JMenuItem i) all.add(i.getText());
            assertTrue(all.stream().anyMatch(t -> t.startsWith("Set up scans")), all.toString());
            assertTrue(all.stream().noneMatch(t -> t.matches("(Start|Pause|Resume|Stop|Try again|Run).*")), all.toString());
        });
    }

    /** Nguoi dung che nut Resume, "..." va Set up scans nhin nhu chu: nut nao cung phai co nen khac nen dong. */
    @Test
    void everyButtonStandsOutFromItsRow() throws Exception {
        List<String> bad = new ArrayList<>();
        Consumer<Boolean> look = dark -> {
            Palette.dark(dark);
            Palette p = Palette.now();
            BufferedImage shot = new BufferedImage(1000, 80, BufferedImage.TYPE_INT_RGB);
            for (Color under : List.of(p.bg(), p.wash())) {
                java.awt.Graphics2D g = shot.createGraphics();
                RowButtons.run(g, grid.view.cols, 40, under, Spot.NONE, 0, Go.START, true);
                RowButtons.setup(g, grid.view.cols, 40, under, Spot.NONE, 0);
                RowButtons.menu(g, grid.view.cols, 40, under, Spot.NONE, 0);
                for (Spot.What w : List.of(Spot.What.GO, Spot.What.STOP, Spot.What.MENU, Spot.What.SETUP)) {
                    Rectangle r = RowButtons.at(grid.view.cols, w, 40);
                    double n = ToneTest.contrast(new Color(shot.getRGB(r.x + 15, r.y + 2)), under);
                    if (n < 1.12) bad.add(String.format("dark %s %s on %s: %.2f", dark, w, under, n));
                }
            }
        };
        with(1000, () -> {
            look.accept(false);
            look.accept(true);
            Palette.dark(false);
        });
        assertEquals(List.of(), bad);
    }
}
