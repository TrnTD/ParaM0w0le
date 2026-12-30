package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.WrapText;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Component;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nguoi dung danh dau bao nham mot API ma ca bon API cung dong bi danh theo, ke ca o host khac. */
class OneApiTest {

    private static void with(BiConsumer<Finds, Hand> test) throws Exception {
        try (Finds f = new Finds()) {
            Desk.ui(() -> {
                f.open();
                try (Hand h = new Hand(f.tab, 1600, 1000)) {
                    Tick.of(f.tab);
                    test.accept(f, h);
                }
            });
        }
    }

    private static List<Finding> alpha(Finds f) {
        return f.all().stream().filter(x -> x.name().equals("alpha")).sorted(Comparator.comparing(Finding::apiId)).toList();
    }

    private static List<Boolean> wrong(Finds f) { return alpha(f).stream().map(Finding::falsePositive).toList(); }

    private static void press(Finds f, Hand h, String text) {
        AbstractButton b = Finds.find(f.view, FlatButton.class, x -> text.equals(x.getText()) && x.isShowing());
        assertNotNull(b, text);
        h.click(b, Hand.middle(b), 0, () -> Tick.of(f.tab));
        Tick.of(f.tab);
        h.settle();
    }

    private static boolean says(Finds f, String text) {
        FindingPanel p = Finds.find(f.view, FindingPanel.class, x -> true);
        return Finds.find(p, WrapText.class, w -> w.getText().equals(text)) != null || Finds.find(p, javax.swing.JLabel.class, w -> text.equals(w.getText())) != null;
    }

    private static JPopupMenu more(Finds f) { return Finds.find(f.view, MenuButton.class, b -> "More".equals(b.getText())).menu(); }

    private static <T extends JMenuItem> T item(Component[] in, Class<T> type, String text) {
        return Arrays.stream(in).filter(type::isInstance).map(type::cast).filter(i -> text.equals(i.getText())).findFirst().orElse(null);
    }

    @Test
    void theButtonChangesOnlyTheApiYouAreLookingAt() throws Exception {
        with((f, h) -> {
            Finding one = alpha(f).get(1);
            f.state.select(one);
            Tick.of(f.tab);
            h.settle();
            press(f, h, "False positive");
            assertEquals(List.of(false, true, false), wrong(f));
            assertSame(one, f.state.finding(), "it stays open so a wrong click is easy to take back");
            assertEquals(2, f.table.lead().size());
            assertTrue(says(f, "Found on 2 APIs, and 1 false positive"));

            press(f, h, "GET /a2");
            assertSame(alpha(f).get(2), f.state.finding());
            assertEquals(List.of(false, true, false), wrong(f));
            press(f, h, "GET /a1 (false positive)");
            press(f, h, "Restore");
            assertEquals(List.of(false, false, false), wrong(f));
            assertEquals(3, f.table.lead().size());
        });
    }

    @Test
    void allApisIsItsOwnChoiceAndSaysHowMany() throws Exception {
        with((f, h) -> {
            f.state.select(alpha(f).get(0));
            item(item(more(f).getComponents(), JMenu.class, "Highlight").getMenuComponents(), JMenuItem.class, Mark.RED.label).doClick(0);
            assertEquals(List.of(Mark.RED, Mark.NONE, Mark.NONE), alpha(f).stream().map(x -> x.tag().mark()).toList());

            JMenu all = item(more(f).getComponents(), JMenu.class, "On all 3 APIs");
            assertNull(item(all.getMenuComponents(), JMenuItem.class, "Restore"));
            item(all.getMenuComponents(), JMenuItem.class, "Mark as false positive").doClick(0);
            assertEquals(List.of(true, true, true), wrong(f));
            f.key("control Z");
            assertEquals(List.of(false, false, false), wrong(f));

            f.state.select(f.first("bravo"));
            assertTrue(Arrays.stream(more(f).getComponents()).noneMatch(c -> c instanceof JMenu m && m.getText().startsWith("On all")));
        });
    }

    @Test
    void apisThatLookTheSameShowTheirHostOrQuery() throws Exception {
        with((f, h) -> {
            f.state.select(alpha(f).get(0));
            Finding a = alpha(f).get(0);
            var req = Lab.get("/a0?y=2");
            f.lab.settings.set(null, "use key", false);
            var other = new com.trntd.param0w0le.net.Service("other.test", 443, true);
            List<ApiEntry> more = f.lab.engine.add(List.of(new Exchange(req, Resp.none()), new Exchange(req, Resp.none()), new Exchange(req.withService(other), Resp.none())), List.<ScanKind>of()).added();
            assertEquals(3, more.size());
            int[] id = {9_000};
            f.lab.engine.findings().restore(more.stream().map(x -> Finding.draft(a.kind(), a.name(), a.input()).title(a.title()).severity(a.severity()).finish(id[0]++, x)).toList());
            f.state.refresh();
            h.settle();
            FindingPanel p = Finds.find(f.view, FindingPanel.class, x -> true);
            assertNotNull(Finds.button(p, "GET /a0?x=1"));
            assertNotNull(Finds.button(p, "GET /a0?y=2"));
            assertTrue(Finds.find(p, FlatButton.class, b -> b.getText().endsWith("(2)")) != null, "two requests that are fully the same are numbered");
            assertTrue(says(f, "other.test"));
            assertEquals("6 APIs, 2 hosts", ((com.trntd.param0w0le.ui.kit.FlatTable.Cell) f.table.getValueAt(f.rows().indexOf("alpha"), FindingColumn.FOUND_ON.ordinal())).text());
        });
    }
}
