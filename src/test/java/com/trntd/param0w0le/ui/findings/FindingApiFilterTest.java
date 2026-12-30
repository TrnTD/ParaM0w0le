package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.kit.FlatTable;
import com.trntd.param0w0le.ui.kit.WrapText;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JPopupMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Loc theo API: dong gop chi con phan cua API do, va moi viec lam tren dong chi dong toi phan dang thay. */
class FindingApiFilterTest {

    private static void with(Consumer<Finds> test) throws Exception {
        try (Finds f = new Finds()) {
            Desk.ui(() -> test.accept(f.open()));
        }
    }

    private static ApiPicker api(Finds f) { return Finds.find(f.view, ApiPicker.class, p -> true); }

    /** Theo thu tu API, vi ba scan chay cung luc nen thu tu tim thay moi lan mot khac. */
    private static List<Finding> alpha(Finds f) {
        return f.all().stream().filter(x -> x.name().equals("alpha")).sorted(Comparator.comparing(Finding::apiId)).toList();
    }

    private static int id(Finds f, int api) { return f.lab.engine.apis().get(api).id(); }

    private static String cell(Finds f, FindingColumn c) { return ((FlatTable.Cell) f.table.getValueAt(f.rows().indexOf("alpha"), c.ordinal())).text(); }

    private static JMenu only(Finds f) {
        JMenu m = new JMenu();
        FindingMenu.fillOnly(m, f.table.lead(), Finds.bar(f.view));
        return m;
    }

    private static boolean says(Finds f, String text) { return Finds.find(f.view, WrapText.class, w -> w.getText().contains(text)) != null; }

    @Test
    void aGroupedRowShowsAndCountsOnlyThatApi() throws Exception {
        with(f -> {
            f.pick("alpha");
            assertEquals("3 APIs", cell(f, FindingColumn.FOUND_ON));
            f.state.select(alpha(f).get(0));
            JMenu m = only(f);
            IntStream.range(0, 3).mapToObj(m::getItem).filter(i -> i.getText().equals("API: GET /a1")).findFirst().orElseThrow().doClick(0);
            assertEquals(id(f, 1), api(f).value());
            assertEquals(List.of("alpha"), f.rows());
            assertEquals("GET /a1", cell(f, FindingColumn.FOUND_ON));
            assertTrue(says(f, "Showing 1 of 5 inputs."));
            // cot phai khong duoc con noi ve API khac
            assertSame(alpha(f).get(1), f.state.finding());
            assertTrue(says(f, "Query param on GET /a1"));
            assertTrue(says(f, "The filters hide the other 2."));
            assertEquals("This API: GET /a1", only(f).getItem(0).getText());
            assertEquals(1, f.table.shownFinds().size());
            f.button("Clear filters").doClick(0);
            assertEquals(5, f.rows().size());
            assertEquals(ApiPicker.EVERY, api(f).value());
            assertFalse(says(f, "The filters hide"));
        });
    }

    @Test
    void actionsTouchOnlyWhatTheRowShows() throws Exception {
        with(f -> {
            List<Finding> alpha = alpha(f);
            Finds.bar(f.view).onlyApi(id(f, 1));
            f.pick("alpha");
            new FindingActions(f.state, f.view, f.state.undoFinds).highlight(f.table.pickedFinds(), Mark.RED);
            assertEquals(List.of(Mark.NONE, Mark.RED, Mark.NONE), alpha.stream().map(x -> x.tag().mark()).toList());
            // nut o cot phai cung chi dong toi API nay
            f.button("False positive").doClick(0);
            assertEquals(List.of(false, true, false), alpha.stream().map(Finding::falsePositive).toList());
            f.key("control Z");
            f.pick("alpha");
            assertNotNull(f.button("Delete"));
            f.key("DELETE");
            assertEquals(6, f.all().size());
            assertEquals(List.of(alpha.get(0), alpha.get(2)), alpha(f));
            assertEquals(0, f.table.getRowCount());
            assertTrue(says(f, "No find matches these filters."));
            f.key("control Z");
            assertEquals(List.of("alpha"), f.rows());
            assertSame(alpha.get(1), f.state.finding());
        });
    }

    @Test
    void offersOnlyApisWithFindsAndForgetsADeletedOne() throws Exception {
        with(f -> {
            assertEquals(3, api(f).items().size());
            f.lab.engine.findings().remove(List.of(alpha(f).get(2)));
            f.state.refresh();
            assertEquals(List.of(id(f, 0), id(f, 1)), api(f).items());
            f.state.select(alpha(f).get(1));
            Finds.bar(f.view).onlyApi(id(f, 1));
            assertEquals(1, f.rows().size());
            f.lab.engine.remove(List.of(f.lab.engine.apis().get(1)));
            f.state.refresh();
            assertEquals("Every API", api(f).getText());
            assertEquals(5, f.rows().size());
            assertNull(f.button("Clear filters"));
            assertEquals(f.picked(), List.of(f.state.finding().name()));
        });
    }

    @Test
    void filterMovesTheDetailToARowThatIsStillThere() throws Exception {
        with(f -> {
            f.pick("delta");
            Finds.bar(f.view).onlyApi(id(f, 2));
            assertEquals(List.of("alpha"), f.picked());
            assertSame(alpha(f).get(2), f.state.finding());
        });
    }

    /** Mo tu tab khac mot ket qua dang bi loc: van hien no, bang noi ro vi sao khong co dong nao duoc chon. */
    @Test
    void aFindOpenedFromElsewhereStaysOpenEvenWhenTheFiltersHideIt() throws Exception {
        with(f -> {
            Finds.bar(f.view).onlyApi(id(f, 1));
            Finding delta = f.first("delta");
            f.state.select(delta);
            f.state.refresh();
            assertSame(delta, f.state.finding());
            assertEquals(List.of(), f.picked());
            assertTrue(says(f, "The filters hide the find shown below."));
            f.pick("alpha");
            assertSame(alpha(f).get(1), f.state.finding());
            assertFalse(says(f, "The filters hide the find shown below."));
        });
    }

    /** Burp doi mau thi bo loc va cach sap xep phai con nguyen. */
    @Test
    void filtersAndSortingSurviveARebuild() throws Exception {
        with(f -> {
            alpha(f).get(1).tag().note("Look");
            Finds.find(f.view, com.trntd.param0w0le.ui.kit.SearchField.class, s -> true).setText("ALpha");
            Finds.bar(f.view).onlyApi(id(f, 1));
            f.button("With a note").doClick(0);
            f.button("Show false positives").doClick(0);
            f.table.getRowSorter().toggleSortOrder(FindingColumn.NAME.ordinal());
            MainTab again = new MainTab(f.state);
            FindingsView v = Finds.find(again, FindingsView.class, x -> true);
            FindingFilter now = Finds.bar(v).value();
            assertEquals(new FindingFilter("alpha", id(f, 1), null, null, null, true, true), now);
            assertEquals("ALpha", Finds.bar(v).search.getText());
            FindingTable t = Finds.find(v, FindingTable.class, x -> true);
            assertEquals(1, t.getRowCount());
            assertEquals(FindingColumn.NAME.ordinal(), t.getRowSorter().getSortKeys().get(0).getColumn());
            again.close();
        });
    }

    @Test
    void menuOffersScanAndSeverityToo() throws Exception {
        with(f -> {
            f.pick("bravo");
            List<String> texts = new ArrayList<>();
            JPopupMenu p = only(f).getPopupMenu();
            for (var c : p.getComponents()) if (c instanceof javax.swing.JMenuItem i) texts.add(i.getText());
            assertEquals(List.of("This API: GET /a0", "This scan: Query params", "This severity: " + f.first("bravo").severity().label), texts);
        });
    }
}
