package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.UiState;
import org.junit.jupiter.api.Test;

import java.awt.Container;
import java.awt.Point;
import java.util.List;
import java.util.Set;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bam hang loc nhu nguoi dung, giua luc nhan va tha luon co mot nhip ve lai. */
class FilterRowTest {

    private static Chip chip(Container in, String start) { return Desk.find(in, Chip.class, c -> c.getText().startsWith(start)); }

    private static void click(Desk d, Hand h, java.awt.Component c) {
        h.click(c, new Point(c.getWidth() / 2, c.getHeight() / 2), 0, () -> Tick.of(d.tab));
        Tick.of(d.tab);
        h.settle();
    }

    private static Set<ApiEntry> shown(Container in) { return Set.copyOf(Desk.find(in, ApiGrid.class, g -> true).shown()); }

    @Test
    void clickingTurnsAFilterOnAndClickingAgainTurnsItOff() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ApiEntry bare = d.apis.get(1);
            ApiEntry ready = d.apis.get(2);
            d.lab.engine.unassign(List.of(bare, ready), ScanKind.QUERY);
            ready.put(ScanJob.ready(ScanKind.HEADER));
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 980)) {
                    Tick.of(d.tab);
                    h.settle();
                    assertEquals("Not started 2", chip(d.tab, "Not started").getText());
                    assertFalse(chip(d.tab, "Running").isEnabled(), "nothing runs now");
                    click(d, h, chip(d.tab, "Not started"));
                    assertEquals(Set.of(bare, ready), shown(d.tab));
                    assertTrue(chip(d.tab, "Not started").on());
                    click(d, h, chip(d.tab, "Done"));
                    assertEquals(10, shown(d.tab).size(), "either of the two, all but the DELETE on hold");
                    click(d, h, chip(d.tab, "Not started"));
                    assertEquals(8, shown(d.tab).size());
                    click(d, h, Desk.button(d.tab, "Show all 11"));
                    assertEquals(11, shown(d.tab).size());
                    assertFalse(chip(d.tab, "Done").on());

                    click(d, h, chip(d.tab, "Not started"));
                    UiState s = d.state;
                    MainTab again = new MainTab(s);
                    s.refresh();
                    assertEquals(Set.of(bare, ready), shown(again), "Burp changed its theme, so the screen was built again");
                    again.close();
                }
            });
        }
    }

    /** Nguoi dung da che: nut nay tung mot minh mot hang khi chua co API nao. */
    @Test
    void newGroupSharesTheFilterRow() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ui(() -> {
                for (boolean empty : new boolean[]{false, true}) {
                    if (empty) d.lab.engine.remove(d.apis);
                    for (int width : new int[]{900, 1200, 1860}) {
                        try (Hand h = new Hand(d.tab, width, 980)) {
                            Tick.of(d.tab);
                            h.settle();
                            java.awt.Component b = Desk.button(d.tab, "New group");
                            java.awt.Component search = Desk.find(d.tab, ApiBar.class, x -> true).search;
                            int at = middle(d, b) - middle(d, search);
                            assertTrue(Math.abs(at) <= 3, "beside the search box at " + width + ", off by " + at);
                            int right = javax.swing.SwingUtilities.convertPoint(b, b.getWidth(), 0, d.tab).x;
                            assertTrue(right > width - 20 && right <= width, "at the right edge at " + width);
                            assertEquals(!empty, Desk.find(d.tab, HostBar.class, x -> true).isVisible(), "no empty row above");
                        }
                    }
                }
            });
        }
    }

    private static int middle(Desk d, java.awt.Component c) { return javax.swing.SwingUtilities.convertPoint(c, 0, c.getHeight() / 2, d.tab).y; }

    @Test
    void tickingDoesNotMoveTheTable() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ui(() -> {
                for (int width : new int[]{1440, 1860}) {
                    try (Hand h = new Hand(d.tab, width, 980)) {
                        Tick.of(d.tab);
                        h.settle();
                        ApiGrid g = Desk.find(d.tab, ApiGrid.class, x -> true);
                        int y = javax.swing.SwingUtilities.convertPoint(g, 0, 0, d.tab).y;
                        d.state.ticked.set(d.apis.subList(0, 3), true);
                        d.state.refresh();
                        h.settle();
                        assertTrue(Desk.button(d.tab, "Group them").isVisible());
                        assertEquals(y, javax.swing.SwingUtilities.convertPoint(g, 0, 0, d.tab).y, "at " + width);
                        d.state.ticked.set(d.apis, false);
                        d.state.refresh();
                    }
                }
            });
        }
    }

    @Test
    void aGroupWithAnApiThatNeverRanIsNotFinished() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            List<ApiEntry> two = d.apis.subList(0, 2);
            d.lab.engine.groups().create(two.get(0).req().service().origin(), "Orders", two);
            var g = d.lab.engine.groups().of(two.get(0));
            assertEquals("Finished", words(d, g));
            d.lab.engine.unassign(List.of(two.get(1)), ScanKind.QUERY);
            assertEquals("1 of 2 not started", words(d, g));
            assertEquals(50, Tally.of(two, false).percent());
            assertEquals("Not started, no scans chosen", ScanWords.summary(two.get(1), false, 0).stream().map(s -> s.text()).reduce("", String::concat));
        }
    }

    private static String words(Desk d, com.trntd.param0w0le.model.ApiGroup g) { return GroupState.of(d.lab.engine, g).say().stream().map(s -> s.text()).reduce("", String::concat); }
}
