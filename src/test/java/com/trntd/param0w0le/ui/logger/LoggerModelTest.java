package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.log.rows.KeepPlace;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class LoggerModelTest {

    private static final LoggerFilter ALL = LoggerFilter.ALL;

    private static LoggerFilter filter(String query, boolean inside, ScanKind kind, int status, int api) {
        return new LoggerFilter(query, inside, kind, status, api, "", TagFilter.ANY);
    }

    private final SettingsStore settings = new SettingsStore();
    private final RequestLog log = new RequestLog(settings);
    private final LoggerModel model = new LoggerModel(log);

    private void send(int api, ScanKind kind, String target, int status, String body) {
        String raw = new String(body.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
        log.add(new ApiEntry(api, Lab.get("/api" + api), Resp.none()), kind,
                new Exchange(Lab.get(target), status == 0 ? Resp.none() : Resp.parse("HTTP/1.1 " + status + " X\r\nServer: nginx\r\n\r\n" + raw, 5)));
    }

    private List<String> targets(LoggerFilter f) {
        model.reset();
        model.add(model.pull().stream().filter(f).toList());
        return IntStream.range(0, model.getRowCount()).mapToObj(i -> model.at(i).target()).toList();
    }

    @Test
    void filters() {
        send(1, ScanKind.QUERY, "/a?Debug=1", 200, "Đơn hàng");
        send(1, ScanKind.HEADER, "/b", 404, "none");
        send(2, ScanKind.QUERY, "/c", 0, "");
        assertEquals(List.of("/a?Debug=1", "/b", "/c"), targets(ALL));
        assertEquals(List.of("/a?Debug=1"), targets(filter("debug", false, null, -1, 0)));
        assertEquals(List.of("/b"), targets(filter("", false, null, 4, 0)));
        assertEquals(List.of("/c"), targets(filter("", false, null, 0, 0)));
        assertEquals(List.of("/b"), targets(filter("", false, ScanKind.HEADER, -1, 1)));
        assertEquals(List.of("/a?Debug=1", "/b"), targets(filter("nginx", true, null, -1, 0)));
        assertEquals(List.of(), targets(filter("nginx", false, null, -1, 0)));
        assertEquals(List.of("/a?Debug=1"), targets(filter("đơn hàng", true, null, -1, 0)));
    }

    @Test
    void keepsThePickedRowWhileRowsComeAndGo() {
        settings.set(null, "log max requests", 100);
        LoggerTable table = new LoggerTable(model);
        for (int i = 0; i < 100; i++) send(1, ScanKind.QUERY, "/" + i, 200, "x".repeat(i));
        model.add(model.pull());
        table.getRowSorter().toggleSortOrder(LoggerColumn.LENGTH.ordinal());
        table.setRowSelectionInterval(80, 80);
        LoggedRequest open = table.picked();
        assertEquals("/80", open.target());
        for (int i = 0; i < 50; i++) send(1, ScanKind.QUERY, "/new" + i, 200, "");
        model.add(model.pull());
        assertEquals(100, table.getRowCount());
        assertSame(open, table.picked());
    }

    @Test
    void filtersByHostHighlightAndNote() {
        send(1, ScanKind.QUERY, "/a", 200, "");
        send(1, ScanKind.QUERY, "/b", 200, "");
        send(1, ScanKind.QUERY, "/c", 200, "");
        List<LoggedRequest> all = log.since(0).added();
        log.mark(all.subList(0, 1), Mark.RED);
        log.note(all.subList(1, 2), "Ask Lan about this");
        assertEquals(List.of("/a"), targets(tagged(TagFilter.MARKED)));
        assertEquals(List.of("/a"), targets(tagged(TagFilter.of(Mark.RED))));
        assertEquals(List.of(), targets(tagged(TagFilter.of(Mark.BLUE))));
        assertEquals(List.of("/b"), targets(tagged(TagFilter.NOTED)));
        assertEquals(List.of("/b"), targets(filter("ask lan", false, null, -1, 0)));
        assertEquals(3, targets(new LoggerFilter("", false, null, -1, 0, "WWW.shop.test", TagFilter.ANY)).size());
        assertEquals(List.of(), targets(new LoggerFilter("", false, null, -1, 0, "other.test", TagFilter.ANY)));
    }

    private static LoggerFilter tagged(TagFilter t) { return new LoggerFilter("", false, null, -1, 0, "", t); }

    /** Xoa roi rac nhieu cho thi bang bao doi het mot lan, phan chon va cho cuon van phai con. */
    @Test
    void scatteredDeletesAndUndoKeepTheSelection() {
        LoggerTable table = new LoggerTable(model);
        for (int i = 0; i < 200; i++) send(1, ScanKind.QUERY, "/" + i, 200, "x".repeat(i));
        KeepPlace.during(table, model, true, () -> model.add(model.pull()));
        table.getRowSorter().toggleSortOrder(LoggerColumn.LENGTH.ordinal());
        table.getRowSorter().toggleSortOrder(LoggerColumn.LENGTH.ordinal());
        List<LoggedRequest> all = log.since(0).added();
        table.pick(List.of(all.get(151), all.get(153), all.get(20)));
        assertEquals(List.of("/153", "/151", "/20"), table.pickedAll().stream().map(LoggedRequest::target).toList());
        assertEquals("/151", table.picked().target());
        List<LoggedRequest> gone = log.remove(all.stream().filter(r -> r.id() % 2 == 1).toList());
        KeepPlace.during(table, model, true, () -> model.add(model.pull()));
        assertEquals(100, table.getRowCount());
        assertEquals(List.of("/153", "/151"), table.pickedAll().stream().map(LoggedRequest::target).toList());
        assertEquals("/151", table.picked().target());
        log.restore(gone);
        KeepPlace.during(table, model, true, () -> model.add(model.pull()));
        assertEquals(all, model.rows());
        assertEquals(List.of("/153", "/151"), table.pickedAll().stream().map(LoggedRequest::target).toList());
    }
}
