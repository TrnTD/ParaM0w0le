package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Parts;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.BurpActions;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SearchField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JMenu;
import javax.swing.SwingUtilities;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggerViewTest {

    private final Lab lab = new Lab(DemoSite.site());
    private final RequestLog log = lab.engine.requests();
    private final List<String> sent = new ArrayList<>();
    private List<ApiEntry> apis;
    private UiState state;
    private LoggerView view;
    private LoggerTable table;

    @BeforeEach
    void open() throws Exception {
        apis = lab.engine.add(DemoSite.requests(), List.of()).added();
        BurpActions burp = (BurpActions) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{BurpActions.class}, (p, m, args) -> {
            if (m.getName().startsWith("to")) sent.add(m.getName() + " " + ((Exchange) args[0]).req().target());
            return m.invoke(DemoSite.burp(false), args);
        });
        state = new UiState(lab.engine, lab.settings, burp);
        for (int i = 0; i < 40; i++) send(i);
        ui(this::build);
    }

    @AfterEach
    void close() { lab.engine.close(); }

    private Object build() {
        view = new LoggerView(state);
        table = Parts.find(view, LoggerTable.class, t -> true);
        view.refresh();
        return null;
    }

    /** /0, /1, ... chia deu cho 4 API, cu 5 cai thi co mot cai 404. */
    private void send(int i) {
        log.add(apis.get(i % 4), i % 2 == 0 ? ScanKind.QUERY : ScanKind.HEADER,
                new Exchange(Lab.get("/" + i), Resp.parse("HTTP/1.1 " + (i % 5 == 0 ? 404 : 200) + " X\r\n\r\nbody " + i, 5)));
    }

    private static <T> T ui(Callable<T> work) throws Exception {
        Object[] out = new Object[2];
        SwingUtilities.invokeAndWait(() -> {
            try {
                out[0] = work.call();
            } catch (Throwable e) {
                out[1] = e;
            }
        });
        if (out[1] instanceof Error e) throw e;
        if (out[1] instanceof Exception e) throw e;
        @SuppressWarnings("unchecked") T t = (T) out[0];
        return t;
    }

    private void pick(int... rows) {
        table.clearSelection();
        for (int r : rows) table.addRowSelectionInterval(r, r);
    }

    private List<String> picked() { return table.pickedAll().stream().map(LoggedRequest::target).toList(); }

    private List<String> logged() { return log.since(0).added().stream().map(LoggedRequest::target).toList(); }

    @Test
    void deleteKeyRemovesTheSelectionAndUndoBringsItBack() throws Exception {
        ui(() -> {
            List<String> all = logged();
            pick(3, 4, 9);
            Parts.key(table, "DELETE");
            assertEquals(37, table.getRowCount());
            assertFalse(logged().contains("/9"));
            assertEquals(List.of("/5"), picked());
            Parts.key(table, "DELETE");
            assertEquals(List.of("/6"), picked());
            send(40);
            Parts.key(table, "control Z");
            assertEquals(List.of("/5"), picked());
            Parts.key(table, "control Z");
            assertEquals(List.of("/3", "/4", "/9"), picked());
            all = new ArrayList<>(all);
            all.add("/40");
            assertEquals(all, logged());
            assertEquals(41, table.getRowCount());
            return null;
        });
    }

    @Test
    void theButtonsFollowTheSelection() throws Exception {
        ui(() -> {
            table.clearSelection();
            assertFalse(Parts.button(view, "Delete").isEnabled());
            assertFalse(Parts.button(view, "Highlight").isEnabled());
            pick(0, 1, 2);
            assertTrue(Parts.button(view, "Highlight").isEnabled());
            Parts.button(view, "Delete 3").doClick(0);
            assertEquals(37, log.size());
            assertEquals(List.of("/3"), picked());
            log.note(table.pickedAll(), "look again");
            view.tagsChanged();
            assertTrue(Parts.button(view, "Edit note").isEnabled());
            return null;
        });
    }

    @Test
    void deleteOthersShownHiddenAndClear() throws Exception {
        ui(() -> {
            pick(1, 2);
            view.edits.deleteOthers();
            assertEquals(List.of("/1", "/2"), logged());
            view.edits.undo();
            assertEquals(40, table.getRowCount());
            assertEquals(0, view.edits.hiddenCount());
            Parts.find(view, SearchField.class, f -> true).setText("/v2/search");
            LoggerFilters filters = filters();
            filters.only(ScanKind.HEADER);
            int shown = table.getRowCount();
            assertTrue(shown > 0 && shown < 40, "" + shown);
            assertEquals(40 - shown, view.edits.hiddenCount());
            view.edits.deleteHidden();
            assertEquals(shown, log.size());
            assertEquals(shown, table.getRowCount());
            view.edits.undo();
            view.edits.deleteShown();
            assertEquals(0, table.getRowCount());
            assertEquals(40 - shown, log.size());
            Parts.button(view, "Clear").doClick(0);
            assertEquals(0, log.size());
            view.edits.undo();
            view.edits.undo();
            assertEquals(40, log.size());
            Parts.button(view, "Clear filters").doClick(0);
            assertEquals(40, table.getRowCount());
            assertFalse(Parts.button(view, "Clear filters").isVisible());
            return null;
        });
    }

    private LoggerFilters filters() { return view.filters; }

    @Test
    void notesAndHighlights() throws Exception {
        ui(() -> {
            assertEquals(10, table.getColumnCount());
            pick(0, 1);
            view.edits.mark(Mark.GREEN);
            assertEquals(Mark.GREEN, table.markOf(1));
            assertEquals(Mark.NONE, table.markOf(2));
            view.edits.askNote = (what, now) -> "look\nhere";
            Parts.key(table, "control M");
            assertEquals(11, table.getColumnCount());
            assertEquals("Note", table.getColumnName(10));
            Parts.find(view, SearchField.class, f -> true).setText("here");
            view.edits.askNote = (what, now) -> {
                assertEquals("look\nhere", now);
                return null;
            };
            Parts.key(table, "control M");
            assertTrue(view.edits.noted());
            view.edits.deleteNotes();
            assertEquals(10, table.getColumnCount());
            return null;
        });
    }

    private static JMenu filled(Consumer<JMenu> fill) {
        JMenu m = new JMenu();
        fill.accept(m);
        return m;
    }

    @Test
    void submenusSayWhatTheyWillDo() throws Exception {
        ui(() -> {
            pick(4);
            JMenu only = filled(view.menu::fillOnly);
            assertEquals("This API: " + apis.get(0).label(), only.getItem(0).getText());
            only.getItem(0).doClick(0);
            assertEquals(10, table.getRowCount());
            assertEquals(List.of("/4"), picked());
            JMenu delete = filled(view.menu::fillDelete);
            assertEquals("Everything except the selected rows (39)", delete.getItem(0).getText());
            assertEquals("All rows shown (10)", delete.getItem(1).getText());
            assertEquals("All rows hidden by the filters (30)", delete.getItem(2).getText());
            JMenu columns = filled(view.columns::fill);
            assertEquals("Type", columns.getItem(LoggerColumn.TYPE.ordinal()).getText());
            columns.getItem(LoggerColumn.TYPE.ordinal()).doClick(0);
            assertEquals(9, table.getColumnCount());
            columns.getItem(LoggerColumn.API.ordinal()).doClick(0);
            assertEquals("API", table.getColumnName(2));
            columns.getItem(columns.getItemCount() - 1).doClick(0);
            assertEquals(10, table.getColumnCount());
            assertEquals("Scan", table.getColumnName(2));
            return null;
        });
    }

    @Test
    void sendsEverySelectedRowAndAsksWhenThereAreMany() throws Exception {
        ui(() -> {
            pick(2, 7);
            Parts.key(table, "control R");
            Parts.key(table, "control I");
            assertEquals(List.of("toRepeater /2", "toRepeater /7", "toIntruder /2", "toIntruder /7"), sent);
            sent.clear();
            view.sends.sure = q -> {
                assertEquals("Send 40 requests to Repeater?", q);
                return false;
            };
            table.selectAll();
            Parts.key(table, "control R");
            return null;
        });
        assertEquals(List.of(), sent);
        ui(() -> {
            view.sends.sure = q -> true;
            Parts.key(table, "control R");
            return null;
        });
        for (int i = 0; i < 200 && sent.size() < 40; i++) Thread.sleep(10);
        assertEquals(40, sent.size());
    }

    @Test
    void copies() throws Exception {
        List<String> clip = new ArrayList<>();
        ui(() -> {
            view.sends.clipboard = clip::add;
            pick(1, 2);
            view.sends.copyUrls();
            Parts.key(table, "control C");
            view.sends.copyCurl();
            return null;
        });
        assertEquals("https://www.shop.test/1\nhttps://www.shop.test/2", clip.get(0));
        assertEquals(12, clip.get(1).split("\n")[0].split("\t", -1).length);
        assertEquals(2, clip.get(2).split("\n\n").length);
    }

    @Test
    void exportsManyRowsInTheBackground(@TempDir Path dir) throws Exception {
        for (int i = 40; i < 3_000; i++) send(i);
        Path csv = dir.resolve("a.csv");
        ui(() -> {
            view.refresh();
            view.sends.export(ExportJob.Format.CSV, table.shown(), csv);
            return null;
        });
        for (int i = 0; i < 500 && !Files.exists(csv); i++) Thread.sleep(10);
        assertEquals(3_001, Files.readAllLines(csv).size());
    }

    @Test
    void showRequestsOfAnApiDropsFiltersThatWouldHideThem() throws Exception {
        ui(() -> {
            filters().only(ScanKind.QUERY);
            filters().pinHost("nowhere.test");
            assertEquals(0, table.getRowCount());
            state.showRequests(apis.get(1));
            view.refresh();
            assertEquals(10, table.getRowCount());
            assertTrue(table.shown().stream().allMatch(r -> r.apiId() == apis.get(1).id()));
            state.select(apis.get(2));
            view.refresh();
            assertTrue(table.shown().stream().allMatch(r -> r.apiId() == apis.get(1).id()), "it stays on the API that was asked for");
            ApiPicker api = Parts.find(view, ApiPicker.class, p -> true);
            assertEquals(apis.get(1).id(), api.value());
            assertEquals(apis.get(1).label(), api.getText());
            return null;
        });
    }

    @Test
    void selectedApiFollowsTheApisTab() throws Exception {
        ui(() -> {
            filters().show(ApiPicker.SELECTED);
            for (int i : new int[]{2, 0}) {
                state.select(apis.get(i));
                view.refresh();
                assertEquals(10, table.getRowCount());
                assertTrue(table.shown().stream().allMatch(r -> r.apiId() == apis.get(i).id()));
            }
            build();
            assertEquals(ApiPicker.SELECTED, Parts.find(view, ApiPicker.class, p -> true).value());
            assertEquals(10, table.getRowCount());
            return null;
        });
    }

    /** Request cua API da xoa van con trong Logger, nen phai xem duoc. */
    @Test
    void deletingTheFilteredApiShowsEveryRequestAgain() throws Exception {
        ui(() -> {
            pick(2);
            LoggedRequest r = table.picked();
            filled(view.menu::fillOnly).getItem(0).doClick(0);
            assertEquals(10, table.getRowCount());
            var gone = lab.engine.remove(List.of(apis.get(2)));
            view.refresh();
            assertEquals(40, table.getRowCount());
            assertEquals("Every API", Parts.find(view, ApiPicker.class, p -> true).getText());
            assertEquals(ApiPicker.EVERY, LoggerMemory.of(state).api);
            table.pick(List.of(r));
            JMenu only = filled(view.menu::fillOnly);
            assertEquals("Deleted API, search for its name: " + r.api(), only.getItem(0).getText());
            only.getItem(0).doClick(0);
            assertEquals(10, table.getRowCount());
            assertTrue(table.shown().stream().allMatch(x -> x.apiId() == r.apiId()));
            filters().clear();
            assertEquals(40, table.getRowCount());
            assertEquals(1, gone.apis().size());
            return null;
        });
    }

    @Test
    void filteredApiSurvivesARebuild() throws Exception {
        ui(() -> {
            pick(3);
            filters().only(table.picked());
            build();
            assertEquals(10, table.getRowCount());
            assertEquals(apis.get(3).label(), Parts.find(view, ApiPicker.class, p -> true).getText());
            return null;
        });
    }

    /** Khung duoi khong duoc hien request ma bang dang giau. No tro lai khi bo loc het giau. */
    @Test
    void messageBelowAlwaysBelongsToARowThatIsShown() throws Exception {
        ui(() -> {
            pick(4);
            LoggedRequest r = table.picked();
            assertEquals(r, view.open());
            state.showRequests(apis.get(1));
            view.refresh();
            assertEquals(null, view.open());
            assertEquals(List.of(), picked());
            filters().clear();
            assertEquals(r, view.open());
            assertEquals(List.of("/4"), picked());
            return null;
        });
    }

    @Test
    void enterOpensTheApiAndDeletedApisAreLeftAlone() throws Exception {
        ui(() -> {
            pick(3);
            Parts.key(table, "ENTER");
            assertEquals(UiState.View.APIS, state.view());
            assertEquals(apis.get(3), state.api());
            lab.engine.remove(List.of(apis.get(2)));
            pick(2);
            Parts.key(table, "ENTER");
            assertEquals(apis.get(3), state.api());
            return null;
        });
    }

    /** Burp doi mau thi moi thu nguoi dung da chinh phai con nguyen. */
    @Test
    void rebuildingTheScreenKeepsWhatTheUserSetUp() throws Exception {
        ui(() -> {
            filters().only(ScanKind.QUERY);
            table.getRowSorter().toggleSortOrder(LoggerColumn.LENGTH.ordinal());
            table.getColumnModel().getColumn(LoggerColumn.URL.ordinal() - 1).setPreferredWidth(333);
            LoggerMemory.of(state).columns.put(LoggerColumn.TYPE, false);
            pick(4);
            LoggedRequest open = table.picked();
            Parts.key(table, "DELETE");
            Parts.key(table, "control Z");
            build();
            assertEquals(20, table.getRowCount());
            assertEquals(9, table.getColumnCount());
            assertEquals("Path", table.getColumnName(5));
            assertEquals(333, table.getColumnModel().getColumn(5).getPreferredWidth());
            assertEquals(LoggerColumn.LENGTH.ordinal(), table.getRowSorter().getSortKeys().get(0).getColumn());
            assertEquals(open, table.picked());
            assertFalse(Parts.button(view, "Follow newest") instanceof com.trntd.param0w0le.ui.kit.FlatButton b && b.on());
            view.edits.clear();
            build();
            Parts.key(table, "control Z");
            assertEquals(20, table.getRowCount());
            assertTrue(LoggerMemory.of(state).undo.isEmpty());
            return null;
        });
    }

    /** Ba nhip moi giay, voi 10.000 dong dang chon het, da day va co dong danh dau nam rai rac. */
    @Test
    void refreshStaysQuickWhenTheLogIsFull() throws Exception {
        for (int i = 40; i < 10_000; i++) send(i);
        ui(() -> {
            view.refresh();
            List<LoggedRequest> all = log.since(0).added();
            for (int i = 0; i < 2_000; i += 2) log.mark(all.subList(i, i + 1), Mark.RED);
            table.getRowSorter().toggleSortOrder(LoggerColumn.URL.ordinal());
            table.selectAll();
            long best = Long.MAX_VALUE;
            for (int n = 0; n < 8; n++) {
                for (int i = 0; i < 100; i++) send(20_000 + n * 100 + i);
                long t = System.nanoTime();
                view.refresh();
                best = Math.min(best, System.nanoTime() - t);
            }
            System.out.println("full log " + best / 1e6 + " ms");
            assertEquals(10_000, table.getRowCount());
            assertTrue(best < 150_000_000, "took " + best / 1e6 + " ms");
            long t = System.nanoTime();
            Parts.key(table, "DELETE");
            Parts.key(table, "control Z");
            System.out.println("delete all and undo " + (System.nanoTime() - t) / 1e6 + " ms");
            assertEquals(10_000, table.getRowCount());
            return null;
        });
    }
}
