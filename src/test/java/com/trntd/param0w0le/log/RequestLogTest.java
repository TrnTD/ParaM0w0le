package com.trntd.param0w0le.log;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestLogTest {

    private static final ApiEntry API = new ApiEntry(1, Lab.get("/a"), Resp.none());

    private static void add(RequestLog log, String path, String body) {
        log.add(API, ScanKind.QUERY, new Exchange(Lab.get(path), Resp.parse("HTTP/1.1 200 OK\r\n\r\n" + body, 1)));
    }

    /** Khong duoc sot request nao: so trong Logger phai bang so request that su toi server. */
    @Test
    void keepsEveryRequestTheScansSend() {
        FakeSite site = DemoSite.site();
        Lab lab = new Lab(site).words("debug", "page", "x-forwarded-host").set("max bucketsize", 64);
        lab.engine.add(DemoSite.requests(), List.of(ScanKind.values()));
        lab.engine.start();
        lab.await();
        List<LoggedRequest> all = lab.engine.requests().since(0).added();
        long mb = all.stream().mapToLong(LoggedRequest::size).sum() >> 20;
        assertEquals(site.seen.size(), all.size(), mb + " MB kept");
        long counted = lab.engine.apis().stream().flatMap(a -> a.jobs().stream()).mapToLong(j -> j.requests()).sum();
        assertEquals(counted, all.size());
        assertTrue(all.stream().allMatch(r -> lab.engine.api(r.apiId()).job(r.kind()).state() == JobState.DONE
                || lab.engine.api(r.apiId()).job(r.kind()).state() == JobState.SKIPPED));
        assertTrue(all.stream().anyMatch(r -> r.kind() == ScanKind.HEADER));
    }

    @Test
    void dropsTheOldestWhenFull() {
        SettingsStore s = new SettingsStore();
        s.set(null, "log max requests", 100);
        RequestLog log = new RequestLog(s);
        for (int i = 1; i <= 250; i++) add(log, "/" + i, "x");
        assertEquals(100, log.size());
        assertEquals(150, log.dropped());
        assertEquals(151, log.since(0).added().get(0).id());
        assertEquals(List.of("/249", "/250"), log.since(248).added().stream().map(r -> r.target()).toList());
    }

    @Test
    void staysInsideItsSpaceLimit() {
        SettingsStore s = new SettingsStore();
        s.set(null, "log max space", 10);
        RequestLog log = new RequestLog(s);
        String megabyte = "x".repeat(1024 * 1024);
        for (int i = 0; i < 30; i++) add(log, "/" + i, megabyte);
        assertEquals(9, log.size());
        add(log, "/huge", megabyte.repeat(20));
        assertEquals(1, log.size());
    }

    @Test
    void clearCanBeUndoneAndLoggingCanStop() {
        SettingsStore s = new SettingsStore();
        RequestLog log = new RequestLog(s);
        add(log, "/1", "");
        List<LoggedRequest> gone = log.clear();
        assertEquals(0, log.size());
        assertEquals(0, log.bytes());
        add(log, "/2", "");
        assertEquals(1, log.restore(gone));
        assertEquals(List.of("/1", "/2"), targets(log));
        s.set(null, "log requests", false);
        add(log, "/3", "");
        assertEquals(2, log.size());
    }

    private static List<String> targets(RequestLog log) { return log.since(0).added().stream().map(LoggedRequest::target).toList(); }

    @Test
    void deletedRowsComeBackInPlaceAndTheSizeStaysRight() {
        RequestLog log = new RequestLog(new SettingsStore());
        for (int i = 1; i <= 6; i++) add(log, "/" + i, "x".repeat(i * 100));
        long before = log.bytes();
        List<LoggedRequest> all = log.since(0).added();
        List<LoggedRequest> gone = log.remove(List.of(all.get(1), all.get(3), all.get(5)));
        assertEquals(List.of("/1", "/3", "/5"), targets(log));
        assertEquals(before - gone.stream().mapToLong(LoggedRequest::size).sum(), log.bytes());
        assertEquals(List.of(), log.remove(gone));
        add(log, "/7", "");
        assertEquals(3, log.restore(gone));
        assertEquals(3, log.restore(gone));
        assertEquals(List.of("/1", "/2", "/3", "/4", "/5", "/6", "/7"), targets(log));
        assertEquals(log.since(0).added().stream().mapToLong(LoggedRequest::size).sum(), log.bytes());
    }

    @Test
    void undoStaysInsideTheLimits() {
        SettingsStore s = new SettingsStore();
        s.set(null, "log max requests", 100);
        RequestLog log = new RequestLog(s);
        for (int i = 1; i <= 100; i++) add(log, "/" + i, "x");
        List<LoggedRequest> gone = log.clear();
        for (int i = 101; i <= 160; i++) add(log, "/" + i, "x");
        assertEquals(40, log.restore(gone));
        assertEquals(100, log.size());
        assertEquals("/61", targets(log).get(0));
        assertEquals(60, log.dropped());
    }

    @Test
    void markedRowsOutliveTheOthersButOnlyUpToHalf() {
        SettingsStore s = new SettingsStore();
        s.set(null, "log max requests", 100);
        RequestLog log = new RequestLog(s);
        for (int i = 1; i <= 100; i++) add(log, "/" + i, "x");
        List<LoggedRequest> all = log.since(0).added();
        log.mark(all.subList(0, 20), Mark.RED);
        log.note(all.subList(20, 30), "look again");
        assertTrue(log.hasNotes());
        for (int i = 101; i <= 400; i++) add(log, "/" + i, "x");
        assertEquals(100, log.size());
        assertEquals(all.subList(0, 30), log.since(0).added().subList(0, 30));
        assertEquals(0, log.droppedMarked());

        log.mark(log.since(0).added(), Mark.BLUE);
        for (int i = 401; i <= 500; i++) add(log, "/" + i, "x");
        assertEquals(100, log.size());
        assertEquals(50, log.since(0).added().stream().filter(r -> r.tag().mark() == Mark.BLUE).count());
        assertEquals(50, log.droppedMarked());

        log.mark(log.since(0).added(), Mark.NONE);
        log.note(log.since(0).added(), "");
        for (int i = 501; i <= 600; i++) add(log, "/" + i, "x");
        assertEquals("/501", targets(log).get(0));
        assertEquals(log.since(0).added().stream().mapToLong(LoggedRequest::size).sum(), log.bytes());
    }

    @Test
    void theReaderHearsOnlyWhatChanged() {
        RequestLog log = new RequestLog(new SettingsStore());
        JournalReader<LoggedRequest> reader = new JournalReader<>(log);
        for (int i = 1; i <= 4; i++) add(log, "/" + i, "");
        List<LoggedRequest> all = log.since(0).added();
        assertEquals(new JournalReader.News<>(all, false), reader.next());
        assertEquals(new JournalReader.News<>(List.of(), false), reader.next());
        List<LoggedRequest> gone = log.remove(all.subList(1, 3));
        assertEquals(new JournalReader.News<>(List.of(), true), reader.next());
        assertFalse(reader.knows(all.get(1)));
        log.restore(gone);
        add(log, "/5", "");
        assertEquals(List.of("/2", "/3", "/5"), reader.next().fresh().stream().map(LoggedRequest::target).toList());
        // xoa roi tra lai giua hai nhip thi khong co gi moi
        log.restore(log.clear());
        assertEquals(new JournalReader.News<>(List.of(), false), reader.next());
    }
}
