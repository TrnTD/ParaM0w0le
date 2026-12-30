package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Parts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

import javax.swing.SwingUtilities;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportTest {

    @TempDir
    Path dir;
    private final RequestLog log = new RequestLog(new SettingsStore());

    private void send(Req r, String answer) {
        log.add(new ApiEntry(1, Lab.get("/a"), Resp.none()), ScanKind.QUERY, new Exchange(r, answer.isEmpty() ? Resp.none() : Resp.parse(answer, 12)));
    }

    private static String text(Document d, String tag, int i) { return d.getElementsByTagName(tag).item(i).getTextContent(); }

    private static String decoded(Document d, String tag, int i) {
        return new String(Base64.getDecoder().decode(text(d, tag, i)), StandardCharsets.ISO_8859_1);
    }

    @Test
    void xmlKeepsEveryByte() throws Exception {
        Req odd = Lab.post("/p?a=<b>&c=\u0001]]>", "application/octet-stream", "\u0000\u00ff\r\n");
        send(odd, "HTTP/1.1 200 OK\r\nX: 1\r\n\r\n\u0000\u00fe");
        send(Lab.get("/gone"), "");
        List<LoggedRequest> rows = log.since(0).added();
        log.mark(rows.subList(0, 1), Mark.ORANGE);
        log.note(rows.subList(0, 1), "a < b & c");
        Path file = dir.resolve("out.xml");
        assertEquals(0, Bulk.now(rows, new ExportJob(ExportJob.Format.XML, file)));
        Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
        assertEquals(2, d.getElementsByTagName("item").getLength());
        assertEquals(odd.text(), decoded(d, "request", 0));
        assertEquals("HTTP/1.1 200 OK\r\nX: 1\r\n\r\n\u0000\u00fe", decoded(d, "response", 0));
        assertEquals("a < b & c", text(d, "comment", 0));
        assertEquals("orange", text(d, "highlight", 0));
        assertEquals("", text(d, "response", 1));
        assertEquals("443", text(d, "port", 1));
    }

    @Test
    void csvIsSafeToOpen() throws Exception {
        send(Lab.get("/a,b?q=\"1\""), "HTTP/1.1 404 No\r\nContent-Type: text/html\r\n\r\nabc");
        log.note(log.since(0).added(), "=1+1");
        Path file = dir.resolve("out.csv");
        Bulk.now(log.since(0).added(), new ExportJob(ExportJob.Format.CSV, file));
        List<String> lines = Files.readAllLines(file);
        assertEquals(RowText.CSV_HEAD, lines.get(0));
        assertTrue(lines.get(1).contains(",GET,\"https://www.shop.test/a,b?q=\"\"1\"\"\",404,3,text/html,12,,'=1+1"), lines.get(1));
    }

    @Test
    void longPathsAreExportedWhole() {
        String path = "/x?" + "a".repeat(5_000);
        send(Lab.get(path), "");
        assertEquals("https://www.shop.test" + path, log.since(0).added().get(0).url());
    }

    /** Hong giua chung thi file cu con nguyen va khong de lai file tam. */
    @Test
    void aFailedExportLeavesTheOldFileAlone() throws Exception {
        send(Lab.get("/a"), "");
        Path file = Files.writeString(dir.resolve("out.csv"), "old");
        ExportJob job = new ExportJob(ExportJob.Format.CSV, file);
        assertThrows(IOException.class, () -> Bulk.now(log.since(0).added(), new Bulk.Job() {
            @Override
            public void each(LoggedRequest r) throws IOException {
                job.each(r);
                throw new IOException("disk full");
            }

            @Override
            public void close() throws IOException { job.close(); }
        }));
        assertEquals("old", Files.readString(file));
        try (Stream<Path> left = Files.list(dir)) {
            assertEquals(1, left.count());
        }
    }

    @Test
    void aLongExportShowsProgressAndCanBeStopped() throws Exception {
        for (int i = 0; i < 10_000; i++) send(Lab.get("/" + i), "HTTP/1.1 200 OK\r\n\r\n" + "x".repeat(2_000));
        List<LoggedRequest> rows = log.since(0).added();
        Path whole = dir.resolve("whole.xml");
        long t = System.nanoTime();
        assertEquals("false 0 null", run(rows, whole, false));
        System.out.println("10,000 requests to XML " + (System.nanoTime() - t) / 1e6 + " ms");
        assertEquals(10_000, DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(whole.toFile()).getElementsByTagName("item").getLength());
        Path stopped = dir.resolve("stopped.xml");
        assertEquals("true 0 null", run(rows, stopped, true));
        try (Stream<Path> left = Files.list(dir)) {
            assertEquals(List.of(whole), left.toList());
        }
    }

    private static String run(List<LoggedRequest> rows, Path to, boolean stop) throws Exception {
        CompletableFuture<String> end = new CompletableFuture<>();
        ExportJob job = new ExportJob(ExportJob.Format.XML, to);
        SwingUtilities.invokeAndWait(() -> {
            BulkBar bar = new BulkBar();
            bar.run("Saving", rows, job, (cancelled, missed, error) -> end.complete(cancelled + " " + missed + " " + error));
            assertTrue(bar.isVisible() && bar.busy());
            if (stop) Parts.button(bar, "Cancel").doClick(0);
        });
        return end.get(30, TimeUnit.SECONDS);
    }
}
