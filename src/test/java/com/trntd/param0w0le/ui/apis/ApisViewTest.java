package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.WrapText;
import org.junit.jupiter.api.Test;

import com.trntd.param0w0le.ui.kit.FlatButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.trntd.param0w0le.support.Desk.button;
import static com.trntd.param0w0le.support.Desk.key;
import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bam chuot that vao tab APIs, giua luc bam luon co mot nhip ve lai. */
class ApisViewTest {

    private static void with(boolean scan, BiConsumer<Desk, Hand> test) throws Exception {
        try (Desk d = new Desk(scan, ScanKind.QUERY, ScanKind.HEADER)) {
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 980)) {
                    Tick.of(d.tab);
                    h.settle();
                    test.accept(d, h);
                }
            });
        }
    }

    private static ApiGrid grid(Desk d) { return Desk.find(d.tab, ApiGrid.class, g -> true); }

    private static int line(ApiGrid g, ApiEntry a) {
        for (int i = 0; i < g.getModel().getSize(); i++) if (g.getModel().getElementAt(i) instanceof ApiLine.One o && o.api() == a) return i;
        throw new AssertionError("Not shown: " + a.label());
    }

    /** x: cho bam trong dong. */
    private static void click(Desk d, Hand h, ApiEntry a, int x, int held) {
        ApiGrid g = grid(d);
        Rectangle r = g.getCellBounds(line(g, a), line(g, a));
        h.click(g, new Point(x, r.y + r.height / 2), held, () -> Tick.of(d.tab));
        Tick.of(d.tab);
        h.settle();
    }

    private static List<ApiEntry> ticked(Desk d) { return d.state.ticked.of(grid(d).shown()); }

    private static final int PATH = 200;
    private static final int TICK = 30;

    @Test
    void aClickOpensOneApiAndItsRequest() throws Exception {
        with(true, (d, h) -> {
            for (ApiEntry a : List.of(d.apis.get(3), d.apis.get(0), d.apis.get(7))) {
                click(d, h, a, PATH, 0);
                assertSame(a, d.state.api());
                assertTrue(ticked(d).isEmpty());
                assertNotNull(Desk.find(d.tab, WrapText.class, w -> w.isShowing() && w.getText().equals(a.req().method() + " " + a.req().target())));
                assertNull(d.state.finding());
            }
        });
    }

    @Test
    void ticksAreKeptApartFromTheOpenApi() throws Exception {
        with(true, (d, h) -> {
            List<ApiEntry> l = grid(d).shown();
            click(d, h, l.get(0), PATH, 0);
            click(d, h, l.get(2), TICK, 0);
            click(d, h, l.get(4), TICK, 0);
            assertSame(l.get(0), d.state.api(), "ticking doesn't open");
            assertEquals(List.of(l.get(2), l.get(4)), ticked(d));
            click(d, h, l.get(7), TICK, InputEvent.SHIFT_DOWN_MASK);
            assertEquals(l.subList(4, 8), ticked(d));
            click(d, h, l.get(1), PATH, 0);
            assertTrue(ticked(d).isEmpty());
            button(d.tab, "Undo").doClick(0);
            assertEquals(l.subList(4, 8), ticked(d));
            button(d.tab, "Clear ticks").doClick(0);
            click(d, h, l.get(3), PATH, InputEvent.CTRL_DOWN_MASK);
            assertEquals(List.of(l.get(1), l.get(3)), ticked(d), "Ctrl+click adds to the open API");
        });
    }

    @Test
    void groupTickTakesTheWholeGroupAndTheHeadTakesEverything() throws Exception {
        with(false, (d, h) -> {
            ApiGrid g = grid(d);
            d.lab.engine.groups().create(d.state.host(), "Flow", d.apis.subList(0, 3));
            Tick.of(d.tab);
            Rectangle group = g.getCellBounds(0, 0);
            h.click(g, new Point(TICK, group.y + group.height / 2), 0, () -> Tick.of(d.tab));
            assertEquals(java.util.Set.copyOf(d.apis.subList(0, 3)), java.util.Set.copyOf(ticked(d)));
            Component head = Desk.find(d.tab, ApiGridHead.class, x -> true);
            h.click(head, new Point(TICK, 8), 0, () -> Tick.of(d.tab));
            assertEquals(11, ticked(d).size());
            h.click(head, new Point(TICK, 8), 0, () -> Tick.of(d.tab));
            assertEquals(0, ticked(d).size());
            key(g, "control A");
            assertEquals(11, ticked(d).size());
        });
    }

    @Test
    void arrowsMoveAndSpaceTicks() throws Exception {
        with(false, (d, h) -> {
            ApiGrid g = grid(d);
            List<ApiEntry> l = g.shown();
            click(d, h, l.get(1), PATH, 0);
            Hand.key(g, "DOWN");
            assertSame(l.get(2), d.state.api());
            for (int i = 0; i < 4; i++) Hand.key(g, "UP");
            assertSame(l.get(0), d.state.api());
            assertEquals(0, g.getSelectedIndex());
            Hand.key(g, "SPACE");
            assertEquals(List.of(l.get(0)), ticked(d));
        });
    }

    @Test
    void theFoundNumberOpensTheFirstFind() throws Exception {
        with(true, (d, h) -> {
            ApiEntry a = d.apis.get(0);
            click(d, h, d.apis.get(3), PATH, 0);
            d.state.showOriginal();
            click(d, h, a, grid(d).view.cols.x(Col.FOUND) + 10, 0);
            assertSame(a, d.state.api());
            assertEquals(a.id(), d.state.finding().apiId());
        });
    }

    @Test
    void rightClickKeepsATickedGroupAndOpensAnythingElse() throws Exception {
        with(false, (d, h) -> {
            ApiGrid g = grid(d);
            List<ApiEntry> l = g.shown();
            click(d, h, l.get(1), TICK, 0);
            click(d, h, l.get(2), TICK, 0);
            h.rightClick(g, new Point(PATH, g.getCellBounds(line(g, l.get(2)), line(g, l.get(2))).y + 8), () -> Tick.of(d.tab));
            assertEquals(2, ticked(d).size());
            h.rightClick(g, new Point(PATH, g.getCellBounds(line(g, l.get(5)), line(g, l.get(5))).y + 8), () -> Tick.of(d.tab));
            assertEquals(0, ticked(d).size());
            assertSame(l.get(5), d.state.api());
        });
    }

    /** Nguoi dung thay phien khi phai tick roi bam nut moi xoa duoc. */
    @Test
    void rightClickRemovesWithoutTicking() throws Exception {
        with(false, (d, h) -> {
            ApiGrid g = grid(d);
            List<ApiEntry> before = g.shown();
            ApiEntry gone = before.get(3);
            pick(d, h, gone, "Remove from the list");
            assertFalse(d.lab.engine.apis().contains(gone));
            assertEquals(before.size() - 1, g.shown().size());
            key(g, "control Z");
            assertEquals(before, g.shown());

            click(d, h, before.get(1), TICK, 0);
            click(d, h, before.get(2), TICK, 0);
            assertNull(Desk.find(d.tab, FlatButton.class, b -> b.getText().equals("Remove")));
            pick(d, h, before.get(2), "Remove 2 APIs from the list");
            assertEquals(before.size() - 2, g.shown().size());
        });
    }

    /** Chuot phai vao dong cua API nay roi bam muc cuoi cung cua menu. */
    private static void pick(Desk d, Hand h, ApiEntry a, String last) {
        ApiGrid g = grid(d);
        h.rightClick(g, new Point(PATH, g.getCellBounds(line(g, a), line(g, a)).y + 8), () -> Tick.of(d.tab));
        JPopupMenu m = h.menu();
        JMenuItem i = (JMenuItem) m.getComponent(m.getComponentCount() - 1);
        assertEquals(last, i.getText());
        i.doClick(0);
        Tick.of(d.tab);
        h.settle();
    }

    @Test
    void deletingTheOpenApiOpensTheNextOneAndUndoBringsItBack() throws Exception {
        with(true, (d, h) -> {
            ApiGrid g = grid(d);
            List<ApiEntry> before = g.shown();
            int finds = d.lab.engine.findings().all().size();
            ApiEntry gone = before.get(4);
            click(d, h, gone, PATH, 0);
            d.lab.engine.findings().of(gone.id()).stream().findFirst().ifPresent(d.state::select);
            Finding open = d.state.finding();
            key(g, "DELETE");
            assertFalse(d.lab.engine.apis().contains(gone));
            assertSame(before.get(5), d.state.api());
            key(g, "control Z");
            assertEquals(before, g.shown());
            assertSame(gone, d.state.api());
            assertSame(open, d.state.finding());
            assertEquals(finds, d.lab.engine.findings().all().size());
            key(g, "control A");
            key(g, "DELETE");
            assertTrue(d.lab.engine.apis().isEmpty());
            assertNull(d.state.api());
            assertNotNull(Desk.find(d.tab, WrapText.class, w -> w.isShowing() && w.getText().startsWith("No APIs yet")));
        });
    }

    @Test
    void railOpensEveryFindAndTheOriginalRequest() throws Exception {
        with(true, (d, h) -> {
            ApiEntry a = d.apis.get(0);
            click(d, h, a, PATH, 0);
            List<Finding> all = d.lab.engine.findings().of(a.id());
            assertEquals(2, all.size());
            for (Finding f : List.of(all.get(1), all.get(0), all.get(1))) {
                h.settle();
                WrapText name = Desk.find(d.tab, WrapText.class, w -> w.isShowing() && w.getText().equals(f.name()));
                h.click(name, Hand.middle(name), 0, () -> Tick.of(d.tab));
                Tick.of(d.tab);
                assertSame(f, d.state.finding());
            }
            h.settle();
            Component original = Desk.find(d.tab, javax.swing.JLabel.class, x -> x.isShowing() && x.getText().equals("Original request"));
            h.click(original, Hand.middle(original), 0, () -> Tick.of(d.tab));
            Tick.of(d.tab);
            assertNull(d.state.finding());
        });
    }

    @Test
    void deletingAFindInTheApisTabCanBeUndoneThere() throws Exception {
        with(true, (d, h) -> {
            ApiEntry a = d.apis.get(0);
            click(d, h, a, grid(d).view.cols.x(Col.FOUND) + 10, 0);
            Finding f = d.state.finding();
            button(shown(d), "Delete").doClick(0);
            assertEquals(1, d.lab.engine.findings().of(a.id()).size());
            button(shown(d), "Undo").doClick(0);
            assertSame(f, d.state.finding());
            button(shown(d), "False positive").doClick(0);
            assertTrue(f.falsePositive());
            assertEquals(1, new Found(d.lab.engine.findings().all()).of(a));
        });
    }

    private static Container shown(Desk d) { return Desk.find(d.tab, ApisView.class, v -> true); }

    @Test
    void longPathsWrapSoTheyCanBeRead() throws Exception {
        try (Desk d = new Desk(false)) {
            ui(() -> {
                d.lab.engine.add(List.of(new com.trntd.param0w0le.net.Exchange(com.trntd.param0w0le.support.Lab.get("/v1/" + "customers/subscriptions/".repeat(8) + "end?x=1"), com.trntd.param0w0le.net.Resp.none())), List.of());
                for (int w : new int[]{1860, 700}) {
                    try (Hand h = new Hand(d.tab, w, 860)) {
                        Tick.of(d.tab);
                        h.settle();
                        Tick.of(d.tab);
                        ApiGrid g = grid(d);
                        ApiEntry a = d.lab.engine.apis().get(11);
                        int i = line(g, a);
                        assertTrue(g.getCellBounds(i, i).height > g.getCellBounds(line(g, d.apis.get(3)), line(g, d.apis.get(3))).height, "wide " + w);
                    }
                }
            });
        }
    }

    @Test
    void aNewFindIsAnnouncedOnTheLogLineAndCanBeOpened() throws Exception {
        try (Desk d = new Desk(false)) {
            ui(() -> d.tab.addNotify());
            d.lab.engine.assign(List.of(d.apis.get(0)), ScanKind.QUERY);
            d.lab.engine.start();
            d.lab.await();
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1440, 860)) {
                    d.state.select(d.apis.get(5));
                    Tick.of(d.tab);
                    h.settle();
                    Component show = button(Desk.find(d.tab, com.trntd.param0w0le.ui.log.LogPanel.class, x -> true), "Show");
                    assertTrue(show.isShowing());
                    h.click(show, Hand.middle(show), 0, () -> Tick.of(d.tab));
                    assertSame(d.apis.get(0), d.state.api());
                    assertEquals("debug", d.state.finding().name());
                }
            });
        }
    }

    @Test
    void eachFilterKeepsTheRightApis() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ApiEntry a = d.apis.get(0);
            ApiEntry b = d.apis.get(5);
            a.tag().mark(Mark.RED);
            a.tag().note("ask about admin");
            b.job(ScanKind.QUERY).finish(JobState.FAILED, "No answer");
            d.lab.engine.unassign(List.of(d.apis.get(1), d.apis.get(2)), ScanKind.QUERY);
            d.apis.get(2).put(ScanJob.ready(ScanKind.HEADER));
            Found all = new Found(d.lab.engine.findings().all());
            ApiFilters f = new ApiFilters();
            Supplier<List<ApiEntry>> on = () -> {
                List<ApiEntry> l = d.apis.stream().filter(x -> f.test(x, all.list(x), false)).toList();
                f.clear();
                return l;
            };
            f.tagged = new ApiFilters.Tagged(Set.of(Mark.RED), false);
            assertEquals(List.of(a), on.get());
            f.tagged = new ApiFilters.Tagged(Set.of(), true);
            assertEquals(List.of(a), on.get());
            f.states.add(Tally.Part.IDLE);
            assertEquals(List.of(d.apis.get(1), d.apis.get(2)), on.get(), "no scans chosen, and chosen but not started");
            f.states.add(Tally.Part.FAIL);
            assertEquals(List.of(b), on.get());
            f.states.add(Tally.Part.NAP);
            assertEquals(List.of(d.apis.get(10)), on.get(), "DELETE on hold");
            f.states.addAll(Set.of(Tally.Part.FAIL, Tally.Part.NAP));
            assertEquals(List.of(b, d.apis.get(10)), on.get(), "either of the two");
            f.flipFound();
            List<ApiEntry> found = on.get();
            assertEquals(d.apis.stream().filter(x -> all.of(x) > 0).toList(), found);
            Severity worst = all.list(found.get(0)).get(0).severity();
            f.flip(worst);
            assertTrue(on.get().contains(found.get(0)));
            f.typed = " ADMIN ";
            assertEquals(List.of(a), on.get());
            f.typed = "shop.test";
            assertEquals(d.apis, on.get());
            assertEquals(d.apis.size(), Stream.of(Tally.Part.values()).mapToLong(p -> d.apis.stream().filter(x -> Tally.stage(x, false) == p).count()).sum());
        }
    }

    @Test
    void aSearchThatHidesEverythingSaysSoAndCanBeCleared() throws Exception {
        with(false, (d, h) -> {
            Desk.find(d.tab, SearchField.class, s -> "Search path or note".equals(s.getAccessibleContext().getAccessibleName())).setText("zzz");
            assertEquals(0, grid(d).shown().size());
            h.settle();
            assertTrue(button(d.tab, "Clear search and filters").isShowing());
            button(d.tab, "Clear search and filters").doClick(0);
            assertEquals(11, grid(d).shown().size());
        });
    }

    @Test
    void copiesUrlsAndWholeRequests() throws Exception {
        try (Desk d = new Desk(false)) {
            assertEquals("https://www.shop.test/v2/orders?page=1\nhttps://www.shop.test/v2/cart", Clip.urls(List.of(d.apis.get(0), d.apis.get(3), d.apis.get(0))));
            assertTrue(Clip.requests(List.of(d.apis.get(8))).endsWith("{\"item\":5,\"note\":\"gift\"}"));
        }
    }

    /** Doi mau Burp dung lai ca giao dien, nhung gi dang tick va dang mo phai con. */
    @Test
    void ticksAndTheOpenApiSurviveARebuild() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            List<ApiEntry> on = new ArrayList<>(d.apis.subList(2, 4));
            ui(() -> {
                d.state.select(d.apis.get(6));
                d.state.ticked.set(on, true);
                d.tab.updateUI();
            });
            ui(() -> {
                assertSame(d.apis.get(6), d.state.api());
                assertEquals(2, ticked(d).size());
                assertEquals(UiState.View.APIS, d.state.view());
            });
        }
    }
}
