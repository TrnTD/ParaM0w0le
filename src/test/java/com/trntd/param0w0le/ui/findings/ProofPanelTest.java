package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Undos;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProofPanelTest {

    private static Exchange page(String body) { return new Exchange(Lab.get("/"), Resp.parse(FakeSite.json(body), 9)); }

    /** Chu cua khung ben trai (0) hay ben phai (1) dang hien. */
    private static String text(Container c, int side) {
        List<MessageText> all = new ArrayList<>();
        collect(c, all);
        return all.get(side).getText();
    }

    private static void collect(Container c, List<MessageText> out) {
        for (Component x : c.getComponents()) {
            if (!x.isVisible()) continue;
            if (x instanceof MessageText t) out.add(t); else if (x instanceof Container k) collect(k, out);
        }
    }

    private static ProofPanel view(Finding f) {
        Lab lab = new Lab(DemoSite.site());
        UiState s = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
        JPanel near = new JPanel();
        ProofPanel p = new ProofPanel(s, new FindingActions(s, near, new Undos()), new FindingSender(s, near), List::of);
        p.show(null, f);
        return p;
    }

    private static Finding finding(Exchange normal, Exchange... proof) {
        Finding.Draft d = Finding.draft(ScanKind.QUERY, "debug", "query param").normal(normal);
        for (Exchange x : proof) d.evidence("Proof", x);
        return d.finish(1, new com.trntd.param0w0le.model.ApiEntry(1, Lab.get("/"), Resp.none()));
    }

    @Test
    void everyEvidenceShowsItsOwnMessages() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ProofPanel v = view(finding(page("same"), page("first"), page("second")));
            assertTrue(text(v, 0).startsWith("GET /"));
            assertTrue(text(v, 1).endsWith("first"));
            Finds.find(v, FlatButton.class, b -> Integer.valueOf(1).equals(b.getClientProperty("at"))).doClick(0);
            assertTrue(text(v, 1).endsWith("second"));
            Finds.button(v, "Compare").doClick(0);
            assertTrue(text(v, 0).contains("− same") && text(v, 1).contains("+ first"), text(v, 0) + text(v, 1));
        });
    }

    /** Trang lon tinh o luong khac. Ket qua cua lan truoc khong duoc de len ket qua moi mo. */
    @Test
    void slowComparisonNeverReplacesANewerOne() throws Exception {
        String big = IntStream.range(0, 9_000).mapToObj(i -> "row " + i).collect(Collectors.joining("\n"));
        ProofPanel[] v = new ProofPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            v[0] = view(finding(page(big), page(big.replace("row 50\n", "changed 50\n"))));
            Finds.button(v[0], "Compare").doClick(0);
            assertEquals("Comparing...", text(v[0], 0));
            v[0].show(null, finding(page(big), page(big.replace("row 70\n", "changed 70\n"))));
            assertEquals("Comparing...", text(v[0], 0), "the next find opens on Compare too");
        });
        String[] now = {""};
        for (int i = 0; i < 300 && !now[0].contains("changed"); i++) {
            Thread.sleep(10);
            SwingUtilities.invokeAndWait(() -> now[0] = text(v[0], 1));
        }
        Thread.sleep(100);
        SwingUtilities.invokeAndWait(() -> now[0] = text(v[0], 1));
        assertTrue(now[0].contains("changed 70") && !now[0].contains("changed 50"), now[0]);
    }

    /** Hai ben luon thang hang: dong giong nhau nam cung mot hang. */
    @Test
    void comparedSidesStayLevelAndJumpThroughTheChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String body = IntStream.range(0, 40).mapToObj(String::valueOf).collect(Collectors.joining("\n"));
            ProofPanel v = view(finding(page(body), page(body.replace("\n10\n", "\nten\nmore\n").replace("\n30\n", "\nthirty\n"))));
            Finds.button(v, "Compare").doClick(0);
            List<String> a = text(v, 0).lines().toList();
            List<String> b = text(v, 1).lines().toList();
            assertEquals(a.size(), b.size());
            for (int i = 0; i < a.size(); i++) if (a.get(i).startsWith("  ")) assertEquals(a.get(i), b.get(i));
            assertTrue(Finds.find(v, JLabel.class, l -> l.getText().equals("1 of 2 changes")) != null);
            Finds.button(v, "Next change").doClick(0);
            MessageText t = Finds.find(Finds.find(v, SideCompare.class, x -> true), MessageText.class, x -> true);
            assertTrue(t.getText().substring(t.getCaretPosition()).startsWith("− 10"), t.getText());
            Finds.button(v, "Next change").doClick(0);
            assertTrue(t.getText().substring(t.getCaretPosition()).startsWith("− 30"));
        });
    }

    @Test
    void highlightsTheWholeInputAndWhereItComesBack() {
        Req r = Lab.get("/a?x=1");
        String page = "<a href=\"https://zwrtxqva/js\">";
        Finding.Draft d = Finding.draft(ScanKind.HEADER, "x-forwarded-host", "header").marker("zwrtxqva").normal(new Exchange(r, Resp.parse(FakeSite.json("<a>"), 1)));
        Exchange x = new Exchange(r.withHeader("X-Forwarded-Host", "zwrtxqva"), Resp.parse(FakeSite.json(page), 1));
        Finding f = d.evidence("With it", x).finish(1, new ApiEntry(1, r, Resp.none()));
        assertEquals(new Highlight("X-Forwarded-Host: zwrtxqva", "zwrtxqva"), Highlight.of(f, x));

        Exchange longer = new Exchange(x.req(), Resp.parse(FakeSite.json(page.replace("zwrtxqva", "zwrtxqvav5xu")), 1));
        assertEquals("zwrtxqvav5xu", Highlight.of(f, longer).response());

        Exchange q = new Exchange(Lab.get("/a?x=1&debug=zz1"), Resp.parse(FakeSite.json("{\n  \"debug\": true\n}"), 1));
        Finding g = Finding.draft(ScanKind.QUERY, "debug", "query param").normal(new Exchange(r, Resp.parse(FakeSite.json("{\n}"), 1))).evidence("With it", q).finish(2, new ApiEntry(1, r, Resp.none()));
        assertEquals(new Highlight("debug=zz1", "\"debug\": true"), Highlight.of(g, q));

        Exchange s = new Exchange(Lab.get("/a?x=1&debug=zz1"), Resp.parse("HTTP/1.1 500 Oops\r\n\r\nx", 1));
        assertEquals("HTTP/1.1 500 Oops", Highlight.of(g, s).response());
    }

    @Test
    void taggingKeepsTheOpenTab() throws Exception {
        try (Finds f = new Finds()) {
            SwingUtilities.invokeAndWait(() -> {
                f.open().state.select(f.first("bravo"));
                Finds.button(f.view, "Compare").doClick(0);
                String was = text(f.view, 1);
                f.first("bravo").tag().mark(Mark.BLUE);
                f.first("bravo").tag().note("look here");
                f.state.refresh();
                assertEquals(was, text(f.view, 1));
                assertNotNull(f.button("Edit note"));
                f.state.select(f.first("delta"));
                assertTrue(text(f.view, 1).contains("delta"), text(f.view, 1));
            });
        }
    }

    /** Ba ket qua cung API, cung scan: engine chi giu mot viec, nen phai chay lan luot. */
    @Test
    void checkingSeveralFindsAgainAnswersForEachOne() throws Exception {
        try (Finds f = new Finds()) {
            SwingUtilities.invokeAndWait(() -> {
                f.open().pick("bravo", "charlie", "delta");
                assertEquals(3, Rechecks.start(f.lab.engine, f.table.pickedFinds()));
                assertEquals(0, Rechecks.start(f.lab.engine, f.table.pickedFinds()));
            });
            boolean[] done = {false};
            for (int i = 0; i < 1000 && !done[0]; i++) {
                Thread.sleep(10);
                SwingUtilities.invokeAndWait(() -> {
                    f.state.refresh();
                    done[0] = f.table.pickedFinds().stream().allMatch(x -> Rechecks.status(x).startsWith("Checked again"));
                });
            }
            SwingUtilities.invokeAndWait(() -> f.table.pickedFinds().forEach(x -> assertEquals("Checked again: still there.", Rechecks.status(x))));
            assertEquals(7, f.all().size());
        }
    }
}
