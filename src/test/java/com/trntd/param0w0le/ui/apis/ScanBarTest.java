package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Thanh duoi ten scan phai noi dung da thu bao nhieu tren bao nhieu. */
class ScanBarTest {

    private static final int BLUE = Tally.Part.RUN.color().getRGB();

    private final ApiEntry a = new ApiEntry(1, Lab.get("/x"), Resp.none());

    private ScanJob job(ScanKind kind, JobState state, int names, int tested) {
        ScanJob j = new ScanJob(kind);
        a.put(j);
        j.state(state);
        if (names > 0) j.addNames(Collections.nCopies(names, "n"));
        j.addTested(tested);
        return j;
    }

    private String words() { return ScanWords.summary(a, false, 0).stream().map(Span::text).collect(Collectors.joining()); }

    @Test
    void saysHowManyNamesAreTried() {
        ScanJob j = job(ScanKind.QUERY, JobState.RUNNING, 6_541, 5_167);
        assertEquals("5,167 of 6,541 names", ScanBar.text(ScanBar.of(a)));
        assertEquals("Query params 78%", words());
        a.paused(true);
        assertEquals("5,167 of 6,541 names", ScanBar.text(ScanBar.of(a)));
        a.paused(false);
        j.late(List.of("n", "m"));
        j.addTested(6_541 - 5_167);
        assertEquals("finding timeouts, 2 left", ScanBar.text(j));
        assertEquals("Query params 99%", words());
        assertTrue(Say.of(List.of(a), false).contains("2 names are tried again at the end"), Say.of(List.of(a), false));
        j.finish(JobState.STOPPED, "Stopped");
        assertEquals("6,541 of 6,541 names", ScanBar.text(ScanBar.of(a)));
        j.state(JobState.DONE);
        assertNull(ScanBar.of(a), "nothing to count once it is done");
    }

    @Test
    void theRunningScanGoesBeforeAStoppedOne() {
        job(ScanKind.QUERY, JobState.STOPPED, 10, 4);
        assertEquals("4 of 10 names", ScanBar.text(ScanBar.of(a)));
        job(ScanKind.HEADER, JobState.RUNNING, 0, 0);
        assertEquals("getting ready", ScanBar.text(ScanBar.of(a)));
        job(ScanKind.HEADER, JobState.WAITING, 0, 0);
        assertEquals("4 of 10 names", ScanBar.text(ScanBar.of(a)));
    }

    /** Dong cao len khi scan bat dau va thap lai khi xong, thanh dai dung theo so da thu. */
    @Test
    void theRowMakesRoomOnlyWhileThereIsABar() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 1300)) {
                    ApiGrid grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                    ApiEntry api = d.apis.get(0);
                    tick(d, h);
                    int[] cols = grid.view.cols.w().clone();
                    int before = row(grid, api).height;
                    ScanJob j = api.jobs().get(0);
                    j.addNames(Collections.nCopies(1_000, "n"));
                    j.addTested(500);
                    j.state(JobState.RUNNING);
                    tick(d, h);
                    assertTrue(row(grid, api).height > before);
                    assertEquals(List.of(cols[0], cols[4]), List.of(grid.view.cols.w()[0], grid.view.cols.w()[4]), "columns stay where they are");
                    assertNotNull(ScanBar.of(api));
                    j.state(JobState.DONE);
                    tick(d, h);
                    assertEquals(before, row(grid, api).height);
                }
            });
        }
    }

    private static void tick(Desk d, Hand h) {
        Tick.of(d.tab);
        h.settle();
    }

    private static Rectangle row(ApiGrid grid, ApiEntry a) { return grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)); }

    @Test
    void theBarIsAsLongAsTheShareTried() {
        ScanJob j = job(ScanKind.QUERY, JobState.RUNNING, 1_000, 500);
        assertEquals(55, blue(j, 400), 1);
        assertTrue(blue(j, 190) < 40, "shorter when the column is narrow");
        assertEquals(0, blue(j, 120), "the text goes first");
    }

    private static int blue(ScanJob j, int room) {
        BufferedImage i = new BufferedImage(500, 40, BufferedImage.TYPE_INT_RGB);
        ScanBar.paint(i.createGraphics(), j, Tally.Part.RUN.color(), java.awt.Color.GRAY, 0, 20, room);
        int n = 0;
        for (int x = 0; x < 500; x++) if (i.getRGB(x, 16) == BLUE) n++;
        return n;
    }
}
