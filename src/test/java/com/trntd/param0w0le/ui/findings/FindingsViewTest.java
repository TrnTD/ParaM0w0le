package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SearchField;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FindingsViewTest {

    private static void with(Consumer<Finds> test) throws Exception {
        try (Finds f = new Finds()) {
            SwingUtilities.invokeAndWait(() -> test.accept(f.open()));
        }
    }

    private static SearchField search(Finds f) {
        return Finds.find(f.view, SearchField.class, s -> "Search name, API or note".equals(s.getAccessibleContext().getAccessibleName()));
    }

    @Test
    void deletingARowDeletesItOnEveryApiAndUndoBringsItBack() throws Exception {
        with(f -> {
            List<Finding> before = List.copyOf(f.all());
            assertEquals(7, before.size());
            f.pick("alpha");
            assertNotNull(f.button("Delete 3 finds"));
            f.key("DELETE");
            assertEquals(4, f.all().size());
            assertFalse(f.rows().contains("alpha"));
            f.key("control Z");
            assertEquals(before, List.copyOf(f.all()));
            assertEquals(List.of("alpha"), f.picked());
            f.key("control Z");
            assertEquals(before, List.copyOf(f.all()));
        });
    }

    @Test
    void afterDeletingTheNextRowIsSelected() throws Exception {
        with(f -> {
            List<String> rows = f.rows();
            f.pick(rows.get(1), rows.get(2));
            f.button("Delete 2 finds").doClick(0);
            assertEquals(List.of(rows.get(3)), f.picked());
            assertEquals(rows.get(3), f.state.finding().name());
            f.key("DELETE");
            f.key("DELETE");
            f.key("DELETE");
            assertEquals(0, f.table.getRowCount());
            assertNull(f.state.finding());
            f.key("DELETE");
            for (int i = 0; i < 4; i++) f.key("control Z");
            assertEquals(rows, f.rows());
        });
    }

    @Test
    void selectionAndOpenFindSurviveNewData() throws Exception {
        with(f -> {
            f.pick("bravo", "echo");
            Finding open = f.state.finding();
            f.first("charlie").tag().mark(Mark.RED);
            f.lab.engine.findings().remove(List.of(f.first("delta")));
            f.state.refresh();
            assertEquals(List.of("bravo", "echo"), f.picked().stream().sorted().toList());
            assertSame(open, f.state.finding());
        });
    }

    @Test
    void sortsByWhatTheRowsMeanAndBackAgain() throws Exception {
        with(f -> {
            List<String> start = f.rows();
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            assertEquals(List.of("alpha", "bravo", "charlie", "delta", "echo"), f.rows());
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            assertEquals(List.of("echo", "delta", "charlie", "bravo", "alpha"), f.rows());
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            assertEquals(start, f.rows());
            f.table.getRowSorter().toggleSortOrder(FindingColumn.FOUND_ON.ordinal());
            assertEquals("alpha", f.rows().get(4));
            f.pick("bravo");
            f.key("DELETE");
            assertFalse(f.rows().contains("bravo"));
            assertEquals(4, f.rows().size());
        });
    }

    @Test
    void falsePositivesHideAndComeBack() throws Exception {
        with(f -> {
            f.pick("alpha", "bravo");
            f.button("False positive").doClick(0);
            // nut o cot phai chi noi ve ket qua dang mo
            assertEquals(1, f.all().stream().filter(Finding::falsePositive).map(Finding::name).distinct().count());
            f.key("control Z");
            assertTrue(f.all().stream().noneMatch(Finding::falsePositive));
            f.state.select(f.first("alpha"));
            new FindingActions(f.state, f.view, f.state.undoFinds).falsePositive(f.table.pickedFinds(), true);
            assertFalse(f.rows().contains("alpha"));
            assertTrue(f.state.finding().falsePositive(), "the panel keeps showing it");
            assertNotNull(f.button("Show false positives (3)"));
            f.button("Restore").doClick(0);
            assertTrue(f.rows().contains("alpha"));
        });
    }

    @Test
    void filtersByHighlightNoteAndTextAndCanBeCleared() throws Exception {
        with(f -> {
            f.first("bravo").tag().mark(Mark.RED);
            f.first("delta").tag().note("Ask Lan about this");
            f.state.refresh();
            assertNull(f.button("Clear filters"));
            f.button("With a note").doClick(0);
            assertEquals(List.of("delta"), f.rows());
            f.button("Clear filters").doClick(0);
            assertEquals(5, f.rows().size());
            search(f).setText("ask lan");
            assertEquals(List.of("delta"), f.rows());
            search(f).setText("zzz");
            assertEquals(0, f.table.getRowCount());
            assertFalse(f.button("Export").isEnabled());
            assertFalse(f.button("Delete").isEnabled());
            f.button("Clear filters").doClick(0);
            assertEquals(5, f.rows().size());
            FindingFilter red = new FindingFilter("", 0, null, null, java.util.Set.of(Mark.RED), false, false);
            assertEquals(List.of("bravo"), f.all().stream().filter(red).map(Finding::name).toList());
        });
    }

    @Test
    void enterOpensTheApiAndSelectAllTakesEveryRow() throws Exception {
        with(f -> {
            f.key("control A");
            assertEquals(5, f.table.getSelectedRowCount());
            assertNotNull(f.button("Delete 7 finds"));
            f.pick("alpha");
            Finding second = f.all().stream().filter(x -> x.name().equals("alpha")).toList().get(1);
            f.state.select(second);
            f.pick("bravo");
            f.key("ENTER");
            assertEquals(UiState.View.APIS, f.state.view());
            assertEquals("/a0", f.state.api().req().path());
        });
    }

    @Test
    void groupKeepsDifferentNotesWhenEditedTogether() throws Exception {
        with(f -> {
            List<Finding> alpha = f.all().stream().filter(x -> x.name().equals("alpha")).toList();
            alpha.get(0).tag().note("one");
            alpha.get(2).tag().note("two");
            alpha.get(1).tag().mark(Mark.GREEN);
            InputGroup g = InputGroup.of(alpha).get(0);
            assertEquals("one\ntwo", g.note());
            assertEquals(Mark.GREEN, g.mark());
        });
    }

    @Test
    void refreshIsCheapWithManyFinds() throws Exception {
        with(f -> {
            Finding a = f.first("alpha");
            List<Finding> many = new java.util.ArrayList<>();
            for (int i = 0; i < 3_000; i++) {
                many.add(Finding.draft(a.kind(), "name" + i % 1500, "query param").title("t").finish(1000 + i, f.lab.engine.apis().get(i % 2)));
            }
            f.lab.engine.findings().restore(many);
            f.state.refresh();
            f.table.selectAll();
            f.state.refresh();
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 10; i++) {
                long t = System.nanoTime();
                f.state.refresh();
                best = Math.min(best, System.nanoTime() - t);
            }
            System.out.println("findings refresh " + best / 1e6 + " ms");
            assertTrue(best < 60_000_000, best / 1e6 + " ms");
        });
    }
}
