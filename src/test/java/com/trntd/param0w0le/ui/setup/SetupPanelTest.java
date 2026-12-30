package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.kit.TickBox;
import com.trntd.param0w0le.ui.settings.SettingRow;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import static com.trntd.param0w0le.support.Desk.button;
import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bam that trong cua so Set up scans. */
class SetupPanelTest {

    private interface Work { void with(Desk d, Hand h, SetupPanel p) throws Exception; }

    private static void on(Work w, ScanKind... kinds) throws Exception {
        try (Desk d = new Desk(false, kinds)) {
            ui(() -> {
                SetupPanel p = new SetupPanel(d.state, new Setup(d.state, q -> true), b -> { }, d.state.ticked::clear);
                p.refresh();
                try (Hand h = new Hand(p, 1180, 640)) {
                    w.with(d, h, p);
                }
            });
        }
    }

    private static TickBox tick(SetupPanel p, ScanKind k) { return Desk.find(p, TickBox.class, t -> ("Run " + k.label).equals(t.getAccessibleContext().getAccessibleName())); }

    private static KindRow row(SetupPanel p, ScanKind k) { return Desk.find(p, KindRow.class, r -> r.kind() == k); }

    private static void click(Hand h, SetupPanel p, java.awt.Component c) {
        h.click(c, Hand.middle(c), 0, p::refresh);
        p.refresh();
    }

    @Test
    void tickingOnlyPreparesThisApiAndNothingRunsUntilStart() throws Exception {
        on((d, h, p) -> {
            ApiEntry a = d.apis.get(0);
            d.state.select(a);
            p.refresh();
            click(h, p, tick(p, ScanKind.HEADER));
            click(h, p, tick(p, ScanKind.QUERY));
            assertEquals(List.of(ScanKind.HEADER, ScanKind.QUERY), a.kinds(), "runs in the order it was ticked");
            assertEquals("2", tick(p, ScanKind.QUERY).number());
            assertTrue(a.jobs().stream().allMatch(j -> j.state() == JobState.READY));
            for (ApiEntry other : d.apis.subList(1, 11)) assertTrue(other.jobs().isEmpty(), other.label());
            click(h, p, button(p, "Undo"));
            assertEquals(List.of(ScanKind.HEADER), a.kinds());
            click(h, p, button(p, "Start"));
            assertEquals(JobState.WAITING, a.job(ScanKind.HEADER).state());
            assertFalse(button(p, "Undo").isEnabled(), "requests may already be out");
        });
    }

    @Test
    void theOrderCanBeChanged() throws Exception {
        on((d, h, p) -> {
            ApiEntry a = d.apis.get(0);
            d.state.select(a);
            d.lab.engine.plan().tick(List.of(a), ScanKind.HEADER);
            d.lab.engine.plan().tick(List.of(a), ScanKind.QUERY);
            p.refresh();
            MoveButton up = Desk.find(row(p, ScanKind.QUERY), MoveButton.class, b -> true);
            assertTrue(up.isVisible() && up.isEnabled());
            click(h, p, up);
            assertEquals(List.of(ScanKind.QUERY, ScanKind.HEADER), a.kinds());
            assertEquals("1", tick(p, ScanKind.QUERY).number());
            assertFalse(up.isEnabled());
        });
    }

    @Test
    void aScanThatDoesNotFitCannotBeTicked() throws Exception {
        on((d, h, p) -> {
            d.state.select(d.apis.get(0));
            p.refresh();
            assertFalse(tick(p, ScanKind.BODY).isEnabled());
            d.state.select(d.apis.get(8));
            p.refresh();
            assertTrue(tick(p, ScanKind.BODY).isEnabled());
        });
    }

    @Test
    void severalTickedApisAreSetUpTogether() throws Exception {
        on((d, h, p) -> {
            List<ApiEntry> on = List.of(d.apis.get(0), d.apis.get(8), d.apis.get(3));
            d.state.ticked.set(on, true);
            p.refresh();
            click(h, p, tick(p, ScanKind.HEADER));
            assertTrue(on.stream().allMatch(a -> a.job(ScanKind.HEADER) != null));
            assertNull(d.apis.get(1).job(ScanKind.HEADER));
            click(h, p, tick(p, ScanKind.BODY));
            assertNotNull(d.apis.get(8).job(ScanKind.BODY));
            assertNull(d.apis.get(0).job(ScanKind.BODY), "no body to guess in");
            d.lab.engine.plan().untick(List.of(d.apis.get(3)), ScanKind.HEADER);
            p.refresh();
            assertEquals(TickBox.State.SOME, tick(p, ScanKind.HEADER).state());
            click(h, p, tick(p, ScanKind.HEADER));
            assertEquals(TickBox.State.ON, tick(p, ScanKind.HEADER).state());
            click(h, p, tick(p, ScanKind.HEADER));
            assertTrue(on.stream().allMatch(a -> a.job(ScanKind.HEADER) == null));
            assertTrue(button(p, "Start on").isVisible());
        });
    }

    @Test
    void aSettingChangedHereBelongsToThisApiOnly() throws Exception {
        on((d, h, p) -> {
            ApiEntry a = d.apis.get(0);
            d.state.select(a);
            p.refresh();
            KindRow cookies = row(p, ScanKind.COOKIE);
            h.click(cookies, new Point(90, cookies.getHeight() / 2), 0, p::refresh);
            assertSame(ScanKind.COOKIE, d.state.kind);
            assertTrue(a.jobs().isEmpty(), "opening the settings doesn't tick the scan");
            assertNotNull(Desk.find(p.settings, SettingRow.class, r -> true));
            Level(d, a).set("confirmations", 9);
            p.refresh();
            assertEquals(9, d.lab.settings.value(a, ScanKind.COOKIE, "confirmations"));
            assertEquals(5, d.lab.settings.value(d.apis.get(1), ScanKind.COOKIE, "confirmations"));
            assertTrue(button(p, "Changed only (1)").isVisible());
            click(h, p, button(p, "Use all defaults"));
            assertEquals(5, d.lab.settings.value(a, ScanKind.COOKIE, "confirmations"));
            click(h, p, button(p, "Undo"));
            assertEquals(9, d.lab.settings.value(a, ScanKind.COOKIE, "confirmations"));
        });
    }

    private static com.trntd.param0w0le.settings.Level Level(Desk d, ApiEntry a) { return new Setup(d.state, q -> true).level(List.of(a), ScanKind.COOKIE); }

    @Test
    void theSetupCanBeCopiedToOtherApis() throws Exception {
        on((d, h, p) -> {
            ApiEntry from = d.apis.get(8);
            d.lab.engine.plan().tick(List.of(from), ScanKind.BODY);
            d.lab.engine.plan().tick(List.of(from), ScanKind.HEADER);
            d.lab.settings.set(List.of(from), ScanKind.HEADER, "confirmations", 7);
            d.lab.engine.plan().tick(List.of(d.apis.get(0)), ScanKind.COOKIE);
            boolean[] closed = {false};
            CopySetup c = new CopySetup(d.state, new Setup(d.state, q -> true), from, () -> closed[0] = true);
            assertFalse(button(c, "Copy").isEnabled());
            button(c, "Pick all 10 shown").doClick(0);
            button(c, "Copy to 10 APIs").doClick(0);
            assertTrue(closed[0]);
            assertEquals(List.of(ScanKind.HEADER), d.apis.get(0).kinds(), "a GET has no body to guess");
            assertEquals(List.of(ScanKind.BODY, ScanKind.HEADER), d.apis.get(9).kinds());
            assertEquals(7, d.lab.settings.value(d.apis.get(9), ScanKind.HEADER, "confirmations"));
            assertTrue(d.apis.stream().flatMap(a -> a.jobs().stream()).allMatch(j -> j.state() == JobState.READY));
            d.state.undo.undo();
            assertEquals(List.of(ScanKind.COOKIE), d.apis.get(0).kinds());
            assertTrue(d.apis.get(9).jobs().isEmpty());
        });
    }

    @Test
    void resumingManyDeleteApisAsksOnce() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            var more = d.lab.engine.add(List.of(new com.trntd.param0w0le.net.Exchange(
                    com.trntd.param0w0le.support.Lab.get("/v2/users/7").withMethod("DELETE"), com.trntd.param0w0le.net.Resp.none())), List.of(ScanKind.QUERY)).added().get(0);
            ApiEntry one = d.apis.get(10);
            ui(() -> {
                List<String> asked = new ArrayList<>();
                boolean[] yes = {false};
                Setup act = new Setup(d.state, q -> {
                    asked.add(q);
                    return yes[0];
                });
                act.resume(d.lab.engine.apis());
                assertEquals(1, asked.size());
                assertTrue(one.paused() && more.paused());
                yes[0] = true;
                act.resume(d.lab.engine.apis());
                assertFalse(one.paused() || more.paused());
                act.pause(List.of(one));
                assertTrue(one.paused());
                act.resume(List.of(one));
                assertEquals(2, asked.size());
            });
        }
    }
}
