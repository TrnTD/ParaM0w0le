package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.TextEditor;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.findings.FindRail;
import com.trntd.param0w0le.ui.findings.ProofPanel;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Go thang vao request goc o khung duoi, bam Save. Giua hai lan bam luon co mot nhip cap nhat. */
class EditHereTest {

    private static final String OLD = "User-Agent:";

    private static void with(boolean scan, BiConsumer<Desk, Hand> test) throws Exception {
        try (Desk d = new Desk(scan, ScanKind.QUERY)) {
            Desk.ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 1000)) {
                    tick(d, h);
                    test.accept(d, h);
                }
            });
        }
    }

    private static void tick(Desk d, Hand h) {
        Tick.of(d.tab);
        h.settle();
    }

    private static TextEditor box(Desk d) { return Desk.find(d.tab, TextEditor.class, x -> x.isShowing()); }

    private static AbstractButton button(Desk d, String text) { return Desk.find(d.tab, AbstractButton.class, b -> text.equals(b.getText()) && b.isShowing()); }

    private static boolean says(Desk d, String text) { return Desk.find(d.tab, JLabel.class, l -> l.isShowing() && l.getText().startsWith(text)) != null; }

    private static void press(Desk d, Hand h, String text) {
        AbstractButton b = button(d, text);
        assertNotNull(b, text);
        h.click(b, Hand.middle(b), 0, () -> tick(d, h));
        tick(d, h);
    }

    /** Them mot cookie vao request dang mo, nhu nguoi dung dan session moi. */
    private static void cookie(Desk d, Hand h, String value) {
        TextEditor t = box(d);
        t.insert("Cookie: s=" + value + "\n", t.getText().indexOf(OLD));
        tick(d, h);
    }

    @Test
    void oneClickOnAnApiIsEnoughToTypeAndSaveUsesIt() throws Exception {
        with(true, (d, h) -> {
            ApiEntry a = d.lab.engine.api(d.lab.engine.findings().all().get(0).apiId());
            d.state.select(d.lab.engine.findings().of(a.id()).get(0));
            tick(d, h);
            assertNull(box(d), "a find is open first");
            int finds = d.lab.engine.findings().of(a.id()).size();
            ApiGrid grid = Desk.find(d.tab, ApiGrid.class, g -> true);
            Rectangle row = grid.getCellBounds(grid.indexOf(a), grid.indexOf(a));
            h.click(grid, new Point(200, row.y + 8), 0, () -> tick(d, h));
            tick(d, h);
            assertNotNull(box(d), "one click on the API is enough to type");
            assertTrue(box(d).isEditable());
            assertNull(button(d, "Edit request"));
            assertNull(button(d, "Save"), "nothing to save yet");
            int y = box(d).getLocationOnScreen().y;
            cookie(d, h, "new");
            assertTrue(says(d, "Not saved. Saving puts the scans"));
            assertEquals(y, box(d).getLocationOnScreen().y, "the request doesn't jump while typing");
            assertNull(a.req().header("Cookie"));
            press(d, h, "Save");
            assertEquals("s=new", a.req().header("Cookie"));
            assertEquals(JobState.READY, a.job(ScanKind.QUERY).state());
            assertEquals(finds, d.lab.engine.findings().of(a.id()).size());
            assertNull(button(d, "Save"));
            assertTrue(box(d).getText().contains("Cookie: s=new"));
            press(d, h, "Undo");
            assertNull(a.req().header("Cookie"));
            assertEquals(JobState.DONE, a.job(ScanKind.QUERY).state());
            assertFalse(box(d).getText().contains("Cookie"));
        });
    }

    @Test
    void typingIsNeverLost() throws Exception {
        with(false, (d, h) -> {
            ApiEntry a = d.state.api();
            ApiEntry b = d.state.here().get(1) == a ? d.state.here().get(2) : d.state.here().get(1);
            cookie(d, h, "one");
            int shown = box(d).shown;
            // tra loi cho request goc ve dung luc dang go
            a.answered(a.req(), new Exchange(a.req(), Resp.parse("HTTP/1.1 200 OK\r\n\r\nhi", 1)));
            tick(d, h);
            tick(d, h);
            assertEquals(shown, box(d).shown, "the editor is left alone");
            d.state.select(b);
            tick(d, h);
            assertFalse(box(d).getText().contains("Cookie: s=one"));
            assertNull(button(d, "Save"));
            d.state.select(a);
            tick(d, h);
            assertTrue(box(d).getText().contains("Cookie: s=one"));
            assertNotNull(button(d, "Save"));
            FindRail rail = Desk.find(d.tab, FindRail.class, r -> true);
            assertNotNull(Desk.find(rail, JTextArea.class, t -> t.getText().startsWith("Edited, not saved")));
        });
    }

    @Test
    void theTypedRequestSurvivesAThemeChange() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            Hand[] h = new Hand[1];
            Desk.ui(() -> {
                h[0] = new Hand(d.tab, 1860, 1000);
                tick(d, h[0]);
                box(d).insert("Cookie: s=one\n", box(d).getText().indexOf(OLD));
                d.tab.updateUI();
            });
            Desk.ui(() -> {
                tick(d, h[0]);
                assertTrue(box(d).getText().contains("Cookie: s=one"));
                assertNotNull(button(d, "Save"));
                h[0].close();
            });
        }
    }

    @Test
    void cancelPutsTheSavedRequestBack() throws Exception {
        with(false, (d, h) -> {
            String was = box(d).getText();
            cookie(d, h, "one");
            press(d, h, "Cancel");
            assertEquals(was, box(d).getText());
            assertNull(button(d, "Save"));
            assertNull(button(d, "Cancel"));
        });
    }

    @Test
    void aWrongRequestStaysAndSaysWhy() throws Exception {
        with(false, (d, h) -> {
            ApiEntry a = d.state.api();
            var was = a.req();
            String good = box(d).getText();
            box(d).setText("hello");
            tick(d, h);
            press(d, h, "Save");
            assertSame(was, a.req());
            assertEquals("hello", box(d).getText());
            assertTrue(says(d, "Start with a method and a path"));
            box(d).setText(good + "x");
            tick(d, h);
            assertTrue(says(d, "Not saved."), "the message goes away once it is changed");
        });
    }

    /** Ctrl+R gui dung thu dang thay, ke ca khi chua luu. */
    @Test
    void theShownRequestIsTheOneSentToRepeater() throws Exception {
        with(false, (d, h) -> {
            ProofPanel p = Desk.find(d.tab, ProofPanel.class, x -> x.isShowing());
            assertSame(d.state.api().base(), p.of(d.state.api()));
            TextEditor t = box(d);
            t.insert("Cookie: s=now\n", t.getText().indexOf(OLD));
            assertEquals("s=now", p.of(d.state.api()).req().header("Cookie"));
            t.setText("hello");
            assertSame(d.state.api().base(), p.of(d.state.api()));
        });
    }

    /** Scan tim ra gi do trong luc nguoi dung dang go thi khung van la request ho dang go. */
    @Test
    void aNewFindDoesNotTakeTheRequestAway() throws Exception {
        with(true, (d, h) -> {
            ApiEntry a = d.lab.engine.api(d.lab.engine.findings().all().get(0).apiId());
            List<Finding> later = List.copyOf(d.lab.engine.findings().of(a.id()));
            d.lab.engine.findings().remove(new HashSet<>(later));
            d.state.select(a);
            tick(d, h);
            cookie(d, h, "one");
            d.lab.engine.findings().restore(later);
            tick(d, h);
            assertNull(d.state.finding());
            assertTrue(box(d).getText().contains("Cookie: s=one"));
        });
    }
}
