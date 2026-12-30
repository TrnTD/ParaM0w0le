package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.FlatButton;
import org.junit.jupiter.api.Test;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Khung log voi chuot that, giua hai lan bam luon co mot nhip cap nhat. */
class LogMouseTest {

    private interface Work { void with(Desk d, Hand h, RunsTable t); }

    private static void on(int width, Work w) throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            Desk.ui(() -> {
                try (Hand h = new Hand(d.tab, width, 860)) {
                    Tick.of(d.tab);
                    // khung log dong san, bam vao dong mong de mo
                    java.awt.Component open = Desk.button(Desk.find(d.tab, LogPanel.class, x -> true), "Log");
                    h.click(open, Hand.middle(open), 0, () -> Tick.of(d.tab));
                    Tick.of(d.tab);
                    h.settle();
                    w.with(d, h, table(d));
                }
            });
        }
    }

    private static RunsTable table(Desk d) { return Desk.find(d.tab, RunsTable.class, t -> true); }

    private static JScrollBar bar(RunsTable t) { return ((JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, t)).getVerticalScrollBar(); }

    private static boolean atEnd(RunsTable t) { return bar(t).getValue() + bar(t).getModel().getExtent() >= bar(t).getMaximum() - 24; }

    private static FlatButton pill(Desk d) { return (FlatButton) Desk.find(d.tab, NewPill.class, p -> true).getComponent(0); }

    private static void more(Desk d, Hand h, int n) {
        for (int i = 0; i < n; i++) d.lab.log.info("more " + i);
        Tick.of(d.tab);
        h.settle();
    }

    private static int scan(RunsTable t, int from) {
        for (int i = from; i < t.getRowCount(); i++) if (!t.getValueAt(i, RunsModel.SCAN).toString().isEmpty()) return i;
        throw new AssertionError("No scan row");
    }

    @Test
    void clickingAScanShowsItsStepsAndStays() throws Exception {
        on(1860, (d, h, t) -> {
            LogTable steps = Desk.find(d.tab, LogTable.class, x -> true);
            for (int from : new int[]{0, 4, 2}) {
                int row = scan(t, from);
                String api = t.getValueAt(row, RunsModel.API).toString();
                h.click(t, Hand.row(t, row, 0), 0, () -> more(d, h, 1));
                more(d, h, 2);
                assertEquals(row, t.getSelectedRow());
                assertNotNull(Desk.find(d.tab, com.trntd.param0w0le.ui.kit.Spans.class, l -> l.text().startsWith("Query params on " + api + "  ")), api);
                assertTrue(steps.getRowCount() > 1);
            }
        });
    }

    @Test
    void theNewestLineStaysInViewUntilTheUserReadsSomething() throws Exception {
        on(1860, (d, h, t) -> {
            more(d, h, 30);
            assertTrue(atEnd(t));
            assertFalse(pill(d).isVisible());
            bar(t).setValue(0);
            more(d, h, 3);
            assertEquals(0, bar(t).getValue());
            assertTrue(pill(d).isVisible());
            assertEquals("3 new", pill(d).getText());
            h.click(pill(d), Hand.middle(pill(d)), 0, () -> Tick.of(d.tab));
            h.settle();
            assertTrue(atEnd(t));
            assertFalse(pill(d).isVisible());
            more(d, h, 4);
            assertTrue(atEnd(t));
            // chon mot dong o cuoi de doc thi bang dung yen
            int row = t.getRowCount() - 1;
            h.click(t, Hand.row(t, row, 0), 0, () -> Tick.of(d.tab));
            int before = bar(t).getValue();
            more(d, h, 5);
            assertEquals(before, bar(t).getValue());
            assertEquals(row, t.getSelectedRow());
            assertEquals("5 new", pill(d).getText());
            Hand.key(t, "ESCAPE");
            h.settle();
            assertEquals(0, t.getSelectedRowCount());
            assertTrue(atEnd(t));
        });
    }

    @Test
    void whenNarrowTheStepsOpenUnderTheScan() throws Exception {
        on(1000, (d, h, t) -> {
            int rows = t.getRowCount();
            int row = scan(t, 1);
            Point at = Hand.row(t, row, 0);
            h.click(t, at, 0, () -> Tick.of(d.tab));
            h.settle();
            int open = t.getRowCount();
            assertTrue(open > rows + 1, rows + " " + open);
            assertEquals("Info", t.getValueAt(row + 1, RunsModel.API));
            assertEquals(row, t.getSelectedRow());
            h.click(t, Hand.row(t, row, 0), 0, () -> Tick.of(d.tab));
            assertEquals(rows, t.getRowCount());
            Hand.key(t, "SPACE");
            assertEquals(open, t.getRowCount());
            // xoa mot buoc thi chi mat buoc do
            h.click(t, Hand.row(t, row + 1, 0), 0, () -> Tick.of(d.tab));
            Hand.key(t, "DELETE");
            assertEquals(open - 1, t.getRowCount());
        });
    }

    @Test
    void theLogClosesToAThinLineAndOpensFromAnywhereOnIt() throws Exception {
        on(1440, (d, h, t) -> {
            LogPanel log = Desk.find(d.tab, LogPanel.class, x -> true);
            int tall = log.getHeight();
            FlatButton toggle = (FlatButton) Desk.button(log, "Log");
            h.click(toggle, Hand.middle(toggle), 0, () -> Tick.of(d.tab));
            h.settle();
            assertEquals(log.closedHeight(), log.getHeight());
            LogStrip strip = Desk.find(d.tab, LogStrip.class, x -> true);
            d.lab.log.warn("careful now");
            Tick.of(d.tab);
            assertNotNull(Desk.find(strip, com.trntd.param0w0le.ui.kit.Spans.class, s -> s.text().contains("careful now")));
            assertNotNull(Desk.find(strip, com.trntd.param0w0le.ui.kit.Spans.class, s -> s.text().contains(" found, 1 warning")));
            h.click(strip, new Point(strip.getWidth() / 2, 1), 0, () -> Tick.of(d.tab));
            h.settle();
            assertEquals(tall, log.getHeight());
            assertTrue(table(d).isShowing() && atEnd(table(d)));
        });
    }
}
