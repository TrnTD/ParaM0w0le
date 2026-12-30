package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.SearchField;
import org.junit.jupiter.api.Test;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTabTest {

    private static <T extends Component> T find(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            if (c instanceof Container k) {
                T t = find(k, type, ok);
                if (t != null) return t;
            }
        }
        return null;
    }

    @Test
    void pauseAllHoldsEverythingAndResumeAllGoesOn() throws Exception {
        Lab lab = new Lab(DemoSite.site()).words("debug");
        List<ApiEntry> added = lab.engine.add(DemoSite.requests().subList(0, 4), List.of(ScanKind.QUERY)).added();
        lab.engine.pause();
        SwingUtilities.invokeAndWait(() -> {
            MainTab tab = new MainTab(new UiState(lab.engine, lab.settings, DemoSite.burp(false)));
            FlatButton resume = find(tab, FlatButton.class, b -> b.getText().equals("Resume all"));
            assertNotNull(resume);
            assertTrue(added.stream().allMatch(a -> a.job(ScanKind.QUERY).requests() == 0));
            resume.doClick(0);
            tab.close();
        });
        lab.await();
        assertTrue(added.stream().allMatch(ApiEntry::finished), lab.dump());
        lab.engine.close();
    }

    @Test
    void loggerShowsWhatTheScansSentAndCanStop() throws Exception {
        Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);
        lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY));
        lab.engine.start();
        lab.await();
        SwingUtilities.invokeAndWait(() -> {
            UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
            MainTab tab = new MainTab(state);
            state.go(UiState.View.LOGGER);
            JTable sent = find(tab, JTable.class, t -> t.getColumnCount() == 10);
            assertEquals(lab.engine.requests().size(), sent.getRowCount());
            find(tab, FlatButton.class, b -> b.getText().equals("Stop logging")).doClick(0);
            assertFalse(lab.settings.on("log requests"));
            assertNotNull(find(tab, FlatButton.class, b -> b.getText().equals("Start logging")));
            tab.close();
        });
        lab.engine.close();
    }

    @Test
    void searchInsideMessagesRunsInTheBackground() throws Exception {
        Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);
        lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY));
        lab.engine.start();
        lab.await();
        long want = lab.engine.requests().since(0).added().stream().filter(r -> r.raw().read().resp().contains("select * from orders")).count();
        assertTrue(want > 0);
        JTable[] table = new JTable[1];
        MainTab[] tab = new MainTab[1];
        SwingUtilities.invokeAndWait(() -> {
            UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
            tab[0] = new MainTab(state);
            state.go(UiState.View.LOGGER);
            table[0] = find(tab[0], JTable.class, t -> t.getColumnCount() == 10);
            find(tab[0], SearchField.class, f -> f.getAccessibleContext().getAccessibleName().equals("Search path or API")).setText("SELECT * from");
            find(tab[0], FlatButton.class, b -> b.getText().equals("Search inside messages")).doClick(0);
        });
        int[] rows = {-1};
        for (int i = 0; i < 200 && rows[0] != want; i++) {
            Thread.sleep(20);
            SwingUtilities.invokeAndWait(() -> rows[0] = table[0].getRowCount());
        }
        assertEquals(want, rows[0]);
        SwingUtilities.invokeAndWait(tab[0]::close);
        lab.engine.close();
    }

    @Test
    void newFindsAreCountedUntilTheFindingsTabIsOpened() {
        Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);
        UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
        lab.run(Lab.get("/v2/orders"), ScanKind.QUERY);
        assertEquals(1, state.newFindings());
        assertEquals(0, new UiState(lab.engine, lab.settings, DemoSite.burp(false)).newFindings());
        state.go(UiState.View.FINDINGS);
        assertEquals(0, state.newFindings());
        state.go(UiState.View.APIS);
        assertEquals(0, state.newFindings());
        lab.engine.close();
    }

    /** Giao dien ve lai ba lan moi giay, nen moi lan phai rat nhanh du target co nhieu API. */
    @Test
    void refreshStaysQuickWithManyApis() throws Exception {
        Lab lab = new Lab(DemoSite.site());
        String body = "{" + String.join(",", IntStream.range(0, 200).mapToObj(i -> "\"k" + i + "\":\"value " + i + "\"").toList()) + "}";
        List<Exchange> many = new ArrayList<>();
        for (int i = 0; i < 500; i++) many.add(new Exchange(Lab.post("/v2/a" + i + "?x=1", "application/json", body), Resp.none()));
        lab.engine.add(many, ScanKind.DEFAULTS);
        SwingUtilities.invokeAndWait(() -> {
            UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
            MainTab tab = new MainTab(state);
            for (UiState.View v : UiState.View.values()) {
                state.go(v);
                state.refresh();
                long best = Long.MAX_VALUE;
                for (int i = 0; i < 5; i++) {
                    long t = System.nanoTime();
                    state.refresh();
                    best = Math.min(best, System.nanoTime() - t);
                }
                System.out.println(v + " " + best / 1e6 + " ms");
                assertTrue(best < 60_000_000, v + " took " + best / 1e6 + " ms");
            }
            tab.close();
        });
        lab.engine.close();
    }
}
