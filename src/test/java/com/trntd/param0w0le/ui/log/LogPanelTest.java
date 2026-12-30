package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Parts;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Tone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogPanelTest {

    private final Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);
    private final UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
    private final List<String> dock = new ArrayList<>();
    /** Khung log dong san, cac test nay xem luc no mo. */
    LogPanelTest() { LogMemory.of(state).collapsed = false; }

    private LogPanel panel;
    private RunsTable table;
    private LogTable steps;

    @AfterEach
    void close() { lab.engine.close(); }

    private void build() {
        panel = new LogPanel(state, new LogPanel.Dock() {
            @Override
            public void collapsed(boolean v) { dock.add("collapsed " + v); }

            @Override
            public void maximised(boolean v) { dock.add("maximised " + v); }
        });
        panel.refresh();
        table = Parts.find(panel, RunsTable.class, t -> true);
        steps = Parts.find(panel, LogTable.class, t -> true);
    }

    private LevelButton level(LogLevel l) { return Parts.find(panel, LevelButton.class, b -> b.level() == l); }

    private void lines(int n) { for (int i = 0; i < n; i++) lab.log.info("line " + i); }

    private List<String> shown() { return IntStream.range(0, table.getRowCount()).mapToObj(i -> table.getValueAt(i, RunsModel.WHAT).toString()).toList(); }

    private JMenuItem more(String start) {
        return Stream.of(panel.more.menu().getComponents()).map(JMenuItem.class::cast).filter(m -> m.getText().startsWith(start)).findFirst().orElseThrow();
    }

    @Test
    void copiesDeletesClearsAndUndoes() throws Exception {
        lines(5);
        SwingUtilities.invokeAndWait(() -> {
            build();
            List<String> clip = new ArrayList<>();
            panel.actions.clipboard = clip::add;
            table.setRowSelectionInterval(2, 2);
            more("Copy the selected lines").doClick(0);
            assertTrue(clip.get(0).endsWith("\tInfo\tAll APIs\tline 2"), clip.get(0));
            table.clearSelection();
            more("Copy every line shown").doClick(0);
            assertEquals(5, clip.get(1).split("\n").length);
            table.setRowSelectionInterval(1, 2);
            Parts.key(table, "DELETE");
            assertEquals(List.of("line 0", "line 3", "line 4"), shown());
            assertEquals(1, table.getSelectedRow());
            more("Clear log").doClick(0);
            assertFalse(more("Clear log").isEnabled());
            lab.log.warn("new");
            assertEquals("Undo delete of 3 lines", more("Undo").getText());
            more("Undo").doClick(0);
            Parts.key(table, "control Z");
            assertEquals(List.of("line 0", "line 1", "line 2", "line 3", "line 4", "new"), shown());
            assertFalse(more("Undo").isEnabled());
        });
    }

    @Test
    void aScanIsOneRowWithItsStepsBesideIt() throws Exception {
        lab.log.info("before");
        lab.run(Lab.get("/v2/orders"), ScanKind.QUERY);
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals("before", shown().get(0));
            int row = shown().indexOf("1 found: debug");
            assertEquals("Query params", table.getValueAt(row, RunsModel.SCAN));
            assertEquals(String.format("%,d", lab.engine.apis().get(0).job(ScanKind.QUERY).requests()), table.getValueAt(row, RunsModel.REQUESTS));
            // khong chon gi thi xem lan scan moi nhat
            long wanted = lab.log.snapshot().stream().filter(e -> e.run() != null && e.level() != LogLevel.DEBUG).count();
            assertEquals(wanted, steps.getRowCount());
            assertTrue(steps.getValueAt(0, 2).toString().startsWith("Started Query params"));
            level(LogLevel.INFO).doClick(0);
            assertEquals(1, table.getRowCount());
            assertEquals(1, steps.getRowCount());
            // xoa mot lan scan la xoa ca nhung dong dang bi an
            table.setRowSelectionInterval(0, 0);
            Parts.key(table, "DELETE");
            assertTrue(lab.log.snapshot().stream().allMatch(e -> e.run() == null));
            Parts.key(table, "control Z");
            assertEquals(1, table.getRowCount());
            assertEquals("1 found: debug", table.getValueAt(0, RunsModel.WHAT));
        });
    }

    @Test
    void enterOpensTheFindThenTheApi() throws Exception {
        lab.run(Lab.get("/v2/orders"), ScanKind.QUERY);
        SwingUtilities.invokeAndWait(() -> {
            build();
            state.go(UiState.View.SETTINGS);
            LogEntry found = lab.log.snapshot().stream().filter(e -> e.level() == LogLevel.FOUND).findFirst().orElseThrow();
            Finding f = lab.engine.findings().byId(found.findingId());
            assertNotNull(f);
            table.setRowSelectionInterval(0, 0);
            Parts.key(table, "ENTER");
            assertEquals(UiState.View.APIS, state.view());
            assertEquals(f, state.finding());
            state.go(UiState.View.SETTINGS);
            int row = IntStream.range(0, steps.getRowCount()).filter(i -> steps.getValueAt(i, 2).equals(found.text())).findFirst().orElseThrow();
            steps.setRowSelectionInterval(row, row);
            Parts.key(steps, "ENTER");
            assertEquals(UiState.View.APIS, state.view());
            lab.engine.findings().remove(List.of(f));
            assertNull(panel.actions.finding(found));
            state.go(UiState.View.SETTINGS);
            Parts.key(steps, "ENTER");
            assertEquals(UiState.View.APIS, state.view());
        });
    }

    @Test
    void rebuildingKeepsFiltersAndSize() throws Exception {
        lines(3);
        lab.log.warn("careful");
        SwingUtilities.invokeAndWait(() -> {
            build();
            level(LogLevel.INFO).doClick(0);
            Parts.find(panel, SearchField.class, f -> true).setText("care");
            build();
            assertEquals(List.of("careful"), shown());
            assertEquals("care", Parts.find(panel, SearchField.class, f -> true).getText());
            level(LogLevel.INFO).doClick(0);
            assertEquals(List.of("careful"), shown());
            more("Fill the window").doClick(0);
            assertEquals("Back to normal size", more("Back").getText());
            Parts.button(panel, "Log").doClick(0);
            assertEquals(List.of("maximised true", "maximised false", "collapsed true"), dock);
            dock.clear();
            build();
            assertNull(table);
            assertNotNull(Parts.find(panel, LogStrip.class, s -> true));
            assertTrue(panel.isCollapsed());
        });
    }

    @Test
    void aFullLogStillRefreshesQuicklyAndKeepsTheSelection() throws Exception {
        lines(EventLog.MAX);
        SwingUtilities.invokeAndWait(() -> {
            build();
            table.setRowSelectionInterval(15_000, 15_000);
            String text = table.getValueAt(15_000, RunsModel.WHAT).toString();
            long best = Long.MAX_VALUE;
            for (int n = 0; n < 20; n++) {
                lines(50);
                long t = System.nanoTime();
                panel.refresh();
                best = Math.min(best, System.nanoTime() - t);
            }
            System.out.println("full event log " + best / 1e6 + " ms");
            assertEquals(EventLog.MAX, table.getRowCount());
            assertEquals(text, table.getValueAt(table.getSelectedRow(), RunsModel.WHAT));
            assertTrue(best < 60_000_000, "took " + best / 1e6 + " ms");
        });
    }

    private ApiPicker api() { return Parts.find(panel, ApiPicker.class, p -> true); }

    /** Chon mot muc trong bo loc nhu nguoi dung bam. */
    private void pickApi(int id) {
        api().pick(id);
        panel.refresh();
    }

    @Test
    void eachLevelHasItsOwnColourOnTheButtonAndInTheSteps() throws Exception {
        for (LogLevel l : LogLevel.values()) lab.log.add(l, 0, "All APIs", "a line", 0);
        SwingUtilities.invokeAndWait(() -> {
            build();
            level(LogLevel.DEBUG).doClick(0);
            Set<Tone> seen = EnumSet.noneOf(Tone.class);
            for (int i = 0; i < table.getRowCount(); i++) {
                LogLevel l = LogLevel.values()[i];
                Tone t = level(l).tone();
                assertTrue(level(l).on());
                assertTrue(seen.add(t) && t != Tone.PLAIN, l + " " + t);
                table.setRowSelectionInterval(i, i);
                assertEquals(t.strong(), steps.prepareRenderer(steps.getCellRenderer(0, 1), 0, 1).getForeground());
            }
            assertEquals(5, seen.size());
            level(LogLevel.ERROR).doClick(0);
            assertFalse(level(LogLevel.ERROR).on());
            assertEquals(4, table.getRowCount());
        });
    }

    @Test
    void levelButtonsCountWhatTheOtherFiltersLeave() throws Exception {
        lines(3);
        lab.log.warn("careful");
        lab.log.add(LogLevel.DEBUG, 0, "Network", "line of debug", 0);
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals("Info 3", level(LogLevel.INFO).getText());
            assertEquals("Error 0", level(LogLevel.ERROR).getText());
            // muc dang tat van dem, de biet bat len se thay bao nhieu
            assertEquals("Debug 1", level(LogLevel.DEBUG).getText());
            Parts.find(panel, SearchField.class, f -> true).setText("line");
            assertEquals("Warning 0", level(LogLevel.WARNING).getText());
            assertEquals("Info 3", level(LogLevel.INFO).getText());
            table.setRowSelectionInterval(0, 0);
            Parts.key(table, "DELETE");
            assertEquals("Info 2", level(LogLevel.INFO).getText());
            lab.log.info("line 4");
            panel.refresh();
            assertEquals("Info 3", level(LogLevel.INFO).getText());
        });
    }

    @Test
    void filtersByAnyApiAndForgetsItWhenTheApiIsDeleted() throws Exception {
        List<ApiEntry> apis = lab.engine.add(DemoSite.requests(), List.of()).added();
        for (ApiEntry a : apis) lab.log.add(LogLevel.INFO, a.id(), a.label(), "about " + a.id(), 0);
        lines(1);
        ApiEntry third = apis.get(2);
        SwingUtilities.invokeAndWait(() -> {
            build();
            assertEquals(apis.size() + 1, api().items().size());
            pickApi(third.id());
            assertEquals(List.of("about " + third.id()), shown());
            assertTrue(api().on());
            // Burp doi mau thi khung duoc dung lai, bo loc phai con
            build();
            assertEquals(List.of("about " + third.id()), shown());
            pickApi(ApiPicker.SELECTED);
            state.select(apis.get(0));
            panel.refresh();
            assertEquals(List.of("about " + apis.get(0).id()), shown());
            state.select(apis.get(1));
            panel.refresh();
            assertEquals(List.of("about " + apis.get(1).id()), shown());
            pickApi(third.id());
            lab.engine.remove(List.of(third));
            panel.refresh();
            assertEquals(ApiPicker.EVERY, (int) api().value());
            assertEquals(apis.size() + 1, shown().size());
            assertFalse(api().items().contains(third.id()));
            build();
            assertEquals(ApiPicker.EVERY, (int) api().value());
        });
    }

    @Test
    void anEmptyListExplainsItselfAndTheFiltersCanBeCleared() throws Exception {
        List<ApiEntry> apis = lab.engine.add(DemoSite.requests(), List.of()).added();
        SwingUtilities.invokeAndWait(() -> {
            build();
            JButton clear = (JButton) Parts.button(panel, "Clear filters");
            assertTrue(clear.getParent().isVisible());
            assertFalse(clear.isVisible());
            lines(2);
            panel.refresh();
            assertFalse(clear.getParent().isVisible());
            pickApi(apis.get(0).id());
            assertTrue(clear.isVisible() && clear.getParent().isVisible());
            Parts.find(panel, SearchField.class, f -> true).setText("zzz");
            clear.doClick(0);
            assertEquals(List.of("line 0", "line 1"), shown());
            assertFalse(clear.getParent().isVisible());
            level(LogLevel.INFO).doClick(0);
            assertTrue(clear.getParent().isVisible());
            clear.doClick(0);
            assertEquals(2, shown().size());
            assertTrue(level(LogLevel.INFO).on());
        });
    }
}
