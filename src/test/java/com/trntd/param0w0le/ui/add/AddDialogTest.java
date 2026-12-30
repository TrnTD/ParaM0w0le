package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.ui.BurpActions.Seen;
import org.junit.jupiter.api.Test;

import javax.swing.JList;
import javax.swing.JTextArea;
import java.util.List;
import java.util.Set;

import static com.trntd.param0w0le.support.Desk.button;
import static com.trntd.param0w0le.support.Desk.key;
import static com.trntd.param0w0le.support.Desk.ui;
import static com.trntd.param0w0le.support.Desk.until;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddDialogTest {

    private static Seen seen(String method, String origin, String path) { return new Seen(method, origin, path, !origin.contains("b.test"), () -> { throw new IllegalStateException("gone"); }); }

    @Test
    void filtersCombineAndSkipWhatIsAlreadyAdded() {
        List<Seen> all = SeenFilter.unique(List.of(seen("GET", "https://a.test", "/b"), seen("GET", "https://a.test", "/b"), seen("DELETE", "https://a.test", "/a"),
                seen("GET", "https://b.test", "/logo.png"), seen("POST", "https://b.test", "/c")));
        assertEquals(4, all.size());
        Set<String> have = Set.of("GET https://a.test/b");
        assertEquals(2, new SeenFilter("", "", "", false, false, false, SeenOrder.SITE_MAP).apply(all, have).size());
        assertEquals(4, new SeenFilter("", "", "", true, true, false, SeenOrder.SITE_MAP).apply(all, have).size());
        assertEquals("/a", new SeenFilter("", "", "", true, true, false, SeenOrder.PATH).apply(all, have).get(0).path());
        assertEquals("/c", new SeenFilter("https://b.test", "POST", "", true, true, false, SeenOrder.HOST).apply(all, have).get(0).path());
        assertTrue(new SeenFilter("", "", "", true, true, true, SeenOrder.PATH).apply(all, have).stream().noneMatch(x -> x.origin().contains("b.test")));
        assertEquals(2, new SeenFilter("", "", "b.test", true, true, false, SeenOrder.HOST).apply(all, have).size());
    }

    @Test
    void ticksCanBeInvertedAndSurviveAFilter() throws Exception {
        try (Desk d = new Desk(false)) {
            SeenList[] l = new SeenList[1];
            ui(() -> l[0] = new SeenList(d.state, () -> { }));
            until(() -> !l[0].shown().isEmpty());
            ui(() -> {
                int all = l[0].shown().size();
                l[0].toggle(l[0].shown().subList(0, 3));
                button(l[0], "Invert").doClick(0);
                assertEquals(all - 3, l[0].picked().size());
                button(l[0], "Select none").doClick(0);
                assertTrue(l[0].picked().isEmpty());
                JList<?> rows = Desk.find(l[0], JList.class, x -> true);
                rows.setSelectionInterval(1, 2);
                key(rows, "SPACE");
                assertEquals(2, l[0].picked().size());
                Desk.find(l[0], com.trntd.param0w0le.ui.kit.SearchField.class, s -> true).setText("page11");
                assertEquals(1, l[0].shown().size());
                assertEquals(2, l[0].picked().size());
                button(l[0], "Select all shown").doClick(0);
                assertEquals(3, l[0].picked().size());
            });
        }
    }

    @Test
    void addsPastedRequestsWarnsAboutDeleteAndRemembersTheScans() throws Exception {
        try (Desk d = new Desk(false)) {
            AddDialog[] a = new AddDialog[1];
            ui(() -> {
                a[0] = new AddDialog(d.tab, d.state);
                JTextArea paste = Desk.find(a[0], JTextArea.class, JTextArea::isEditable);
                assertFalse(button(a[0], "Add and scan").isEnabled());
                button(a[0], "None").doClick(0);
                paste.setText("curl -X DELETE https://new.test/v2/x/1");
                assertFalse(button(a[0], "Add and scan").isEnabled());
                assertNotNull(Desk.find(a[0], JTextArea.class, t -> t.isVisible() && t.getText().contains("which can remove real data")));
                ((javax.swing.JCheckBox) button(a[0], ScanKind.HEADER.label)).doClick(0);
                button(a[0], "Add and scan").doClick(0);
                assertFalse(a[0].isDisplayable());
            });
            until(() -> d.lab.engine.apis().size() == d.apis.size() + 1);
            var added = d.lab.engine.apis().get(d.apis.size());
            assertEquals("new.test", added.req().service().host());
            assertNotNull(added.job(ScanKind.HEADER));
            assertEquals(1, added.jobs().size());
            assertFalse(added.holdReason().isEmpty());
            ui(() -> {
                ScanPicks again = new ScanPicks(d.state.settings.usualScans(), () -> { });
                assertEquals(List.of(ScanKind.HEADER), again.chosen());
                again.choose(ScanKind.DEFAULTS);
                again.remember();
            });
        }
    }

    @Test
    void badTextIsNeverDroppedSilentlyAndHugeJobsNeedASecondPress() throws Exception {
        try (Desk d = new Desk(false)) {
            int before = d.lab.engine.apis().size();
            AddDialog[] a = new AddDialog[1];
            ui(() -> a[0] = new AddDialog(d.tab, d.state));
            until(() -> button(a[0], "Select all shown").isEnabled());
            ui(() -> {
                JTextArea paste = Desk.find(a[0], JTextArea.class, JTextArea::isEditable);
                button(a[0], "Select all shown").doClick(0);
                paste.setText("nonsense here");
                button(a[0], "Add and scan").doClick(0);
                assertNotNull(Desk.find(a[0], JTextArea.class, t -> t.isVisible() && t.getText().startsWith("Fix or clear the pasted text first")));
                StringBuilder many = new StringBuilder();
                for (int i = 0; i < 300; i++) many.append("https://new.test/p").append(i).append('\n');
                paste.setText(many.toString());
                button(a[0], "Add and scan").doClick(0);
                assertNotNull(button(a[0], "Add anyway"));
                assertEquals(before, d.lab.engine.apis().size());
                button(a[0], "Add anyway").doClick(0);
            });
            until(() -> d.lab.engine.apis().size() > before);
        }
    }
}
