package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.WrapText;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.event.InputEvent;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bam chuot that vao tab Findings trong luc nhip cap nhat van chay. Bam mot lan la phai an. */
class FindingClickTest {

    private static void with(BiConsumer<Finds, Hand> test) throws Exception {
        try (Finds f = new Finds()) {
            ui(() -> {
                f.open();
                try (Hand h = new Hand(f.tab, 1440, 860)) {
                    Tick.of(f.tab);
                    test.accept(f, h);
                }
            });
        }
    }

    private static void ui(Runnable r) throws Exception { com.trntd.param0w0le.support.Desk.ui(r::run); }

    private static java.awt.Point row(Finds f, String name) { return Hand.row(f.table, f.rows().indexOf(name), 0); }

    /** Dong dang chon, cot chi tiet va ket qua dang mo phai la mot. */
    private static void open(Finds f, String name) {
        String now = "table " + f.picked() + ", open " + f.state.finding().name() + ", detail " + title(f);
        assertEquals("table [" + name + "], open " + name + ", detail " + name, now);
    }

    private static String title(Finds f) { return Finds.find(Finds.find(f.view, FindingPanel.class, p -> true), WrapText.class, t -> true).getText(); }

    private static void click(Finds f, Hand h, String name) {
        h.click(f.table, row(f, name), 0, () -> Tick.of(f.tab));
        Tick.of(f.tab);
    }

    @Test
    void oneClickOpensAnotherFindEvenWhenATickComesWhileTheButtonIsDown() throws Exception {
        with((f, h) -> {
            for (String n : List.of("bravo", "delta", "alpha", "echo", "charlie")) {
                click(f, h, n);
                open(f, n);
            }
        });
    }

    /** Dung dong ho that, giu chuot qua hai nhip nhu mot lan bam cham. */
    @Test
    void aSlowClickWorksWithTheRealTimer() throws Exception {
        try (Finds f = new Finds()) {
            Hand[] h = new Hand[1];
            ui(() -> {
                f.open();
                h[0] = new Hand(f.tab, 1440, 860);
                f.table.setRowSelectionInterval(0, 0);
                h[0].press(f.table, row(f, "delta"));
            });
            Thread.sleep(700);
            ui(() -> h[0].release());
            Thread.sleep(400);
            ui(() -> {
                open(f, "delta");
                h[0].close();
            });
        }
    }

    /** Lam moi tu cho khac, khong qua dong ho, cung khong duoc cuop lua chon dang lam do. */
    @Test
    void aRefreshFromElsewhereDoesNotTakeTheClickAway() throws Exception {
        with((f, h) -> {
            f.pick("bravo");
            h.click(f.table, row(f, "echo"), 0, f.state::refresh);
            f.state.refresh();
            open(f, "echo");
        });
    }

    @Test
    void clickWorksWhileFindsKeepComing() throws Exception {
        with((f, h) -> {
            f.pick("bravo");
            Finding a = f.first("alpha");
            int[] id = {5_000};
            for (String n : List.of("delta", "alpha", "charlie")) {
                h.click(f.table, row(f, n), 0, () -> {
                    int i = id[0]++;
                    f.lab.engine.findings().restore(List.of(Finding.draft(a.kind(), "new" + i, "query param").severity(com.trntd.param0w0le.model.Severity.HIGH).title("t")
                            .finish(i, f.lab.engine.apis().get(0))));
                    Tick.of(f.tab);
                    f.state.refresh();
                });
                Tick.of(f.tab);
                open(f, n);
                assertTrue(f.rows().contains("new" + (id[0] - 1)), "the new find shows up after the click");
            }
        });
    }

    @Test
    void clickWorksAfterSorting() throws Exception {
        with((f, h) -> {
            f.pick("bravo");
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            click(f, h, "alpha");
            open(f, "alpha");
            click(f, h, "echo");
            open(f, "echo");
        });
    }

    @Test
    void ctrlShiftAndDragPickManyRows() throws Exception {
        with((f, h) -> {
            List<String> rows = f.rows();
            click(f, h, rows.get(0));
            h.click(f.table, row(f, rows.get(2)), InputEvent.CTRL_DOWN_MASK, () -> Tick.of(f.tab));
            Tick.of(f.tab);
            assertEquals(List.of(rows.get(0), rows.get(2)), f.picked());
            assertEquals(rows.get(2), title(f));
            h.click(f.table, row(f, rows.get(4)), InputEvent.SHIFT_DOWN_MASK, () -> Tick.of(f.tab));
            Tick.of(f.tab);
            assertEquals(rows.subList(2, 5), f.picked());
            assertEquals(rows.get(4), title(f));
            h.press(f.table, row(f, rows.get(1)));
            Tick.of(f.tab);
            h.drag(f.table, row(f, rows.get(2)));
            Tick.of(f.tab);
            f.state.refresh();
            h.drag(f.table, row(f, rows.get(3)));
            h.release();
            Tick.of(f.tab);
            assertEquals(rows.subList(1, 4), f.picked());
            assertEquals(rows.get(3), title(f));
            assertEquals(rows.get(3), f.state.finding().name());
        });
    }

    /** Bo chon dong duy nhat thi no duoc chon lai, vi cot chi tiet van dang mo no. */
    @Test
    void ctrlClickOnTheOnlyRowKeepsTableAndDetailTogether() throws Exception {
        with((f, h) -> {
            click(f, h, "delta");
            h.click(f.table, row(f, "delta"), InputEvent.CTRL_DOWN_MASK, () -> Tick.of(f.tab));
            Tick.of(f.tab);
            open(f, "delta");
        });
    }

    @Test
    void rightClickOpensTheRowUnderTheMouse() throws Exception {
        with((f, h) -> {
            click(f, h, "bravo");
            h.rightClick(f.table, row(f, "echo"), () -> Tick.of(f.tab));
            Tick.of(f.tab);
            open(f, "echo");
        });
    }

    @Test
    void arrowKeysMoveTheDetailToo() throws Exception {
        with((f, h) -> {
            List<String> rows = f.rows();
            click(f, h, rows.get(0));
            for (int i = 1; i < 4; i++) {
                Hand.key(f.table, "DOWN");
                Tick.of(f.tab);
                open(f, rows.get(i));
            }
            Hand.key(f.table, "UP");
            open(f, rows.get(2));
        });
    }

    /** Nut "Found on ... APIs" bi dung lai khi co them ket qua, nhung lan bam dang do van phai an. */
    @Test
    void sameInputButtonSurvivesARebuildUnderTheMouse() throws Exception {
        with((f, h) -> {
            f.state.select(f.first("alpha"));
            Finding other = f.all().stream().filter(x -> x.name().equals("alpha")).toList().get(2);
            AbstractButton b = Finds.find(f.view, FlatButton.class, x -> x.getText().equals(other.api()));
            assertNotNull(b);
            h.click(b, Hand.middle(b), 0, () -> {
                f.first("alpha").tag().mark(Mark.RED);
                Tick.of(f.tab);
            });
            Tick.of(f.tab);
            assertSame(other, f.state.finding());
            open(f, "alpha");
        });
    }

    @Test
    void clickWorksWithAFilterOn() throws Exception {
        with((f, h) -> {
            f.first("bravo").tag().note("n");
            f.first("echo").tag().note("n");
            f.button("With a note").doClick(0);
            click(f, h, "echo");
            open(f, "echo");
            click(f, h, "bravo");
            open(f, "bravo");
        });
    }
}
