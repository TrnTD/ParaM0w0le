package com.trntd.param0w0le.ui.findings.export;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.util.Json;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportTest {

    private static final String EVIL = "\"><img src=x onerror=alert(1)>```";
    private static final String BODY = "<script>alert('zwrtxqva')</script>\n```\n</pre>";

    @TempDir
    Path dir;

    private final ScanEngine engine = new Lab(new FakeSite(r -> FakeSite.json("{}"))).engine;

    private Finding evil(String body) {
        ApiEntry api = engine.add(List.of(new Exchange(Lab.get("/a?x=<b>"), Resp.none())), List.of()).added().get(0);
        Finding f = Finding.draft(ScanKind.QUERY, EVIL, "query param").title("Shows up <i>here</i>").summary("a & b").marker("zwrtxqva")
                .good("Seen <b>twice</b>").bad("Not cached")
                .normal(new Exchange(Lab.get("/a"), Resp.parse(FakeSite.json("normal"), 5)))
                .evidence("With <u>it</u>", new Exchange(Lab.get("/a?" + EVIL), Resp.parse(FakeSite.json(body), 7))).finish(1, api);
        f.tag().mark(Mark.RED);
        f.tag().note("Hỏi chủ API, =1+1");
        f.falsePositive(true);
        return f;
    }

    private String save(ExportFormat format, Finding f) throws IOException {
        Path to = dir.resolve("out." + format.extension);
        format.save(to, List.of(f), engine);
        return Files.readString(to);
    }

    @Test
    void htmlReportShowsServerTextAsPlainText() throws IOException {
        String html = save(ExportFormat.HTML, evil(BODY));
        assertFalse(html.contains("<img"), html);
        assertFalse(html.contains("<script"), html);
        assertFalse(html.contains("<u>") || html.contains("<i>") || html.contains("<b>twice"), html);
        // dung bang so khoi pre do chinh minh viet ra, nghia la "</pre>" cua may chu khong dong duoc khoi nao
        assertEquals(html.split("<pre>", -1).length, html.split("</pre>", -1).length);
        assertTrue(html.contains("<mark>zwrtxqva</mark>"));
        assertTrue(html.contains("Hỏi chủ API") && html.contains("Marked as a false positive") && html.contains("Not cached (not confirmed)"));
        assertTrue(html.contains("default-src 'none'"));
    }

    @Test
    void hiddenCharactersBecomeVisible() { assertEquals("a\\u202eb\\u0000&lt;\n", Html.text("a\u202eb\0<\n")); }

    @Test
    void markerNeverCutsAnEscapedCharacter() { assertEquals("&amp;<mark>amp</mark>;&lt;", Html.marked("&amp;<", "amp")); }

    @Test
    void jsonKeepsEverythingAndCanBeReadBack() throws IOException {
        Json.Obj root = (Json.Obj) Json.parse(save(ExportFormat.JSON, evil(BODY)));
        Json.Obj f = (Json.Obj) ((Json.Arr) root.map().get("findings")).items().get(0);
        assertEquals(EVIL, ((Json.Str) f.map().get("name")).value());
        assertEquals("Red", ((Json.Str) f.map().get("highlight")).value());
        assertEquals("Hỏi chủ API, =1+1", ((Json.Str) f.map().get("note")).value());
        assertEquals("true", ((Json.Lit) f.map().get("falsePositive")).raw());
        Json.Obj proof = (Json.Obj) ((Json.Arr) f.map().get("evidence")).items().get(0);
        assertTrue(((Json.Str) proof.map().get("response")).value().endsWith(BODY));
        assertEquals("200", ((Json.Lit) proof.map().get("status")).raw());
    }

    @Test
    void jsonDoesNotLoseBinaryBodies() throws IOException {
        Json.Obj root = (Json.Obj) Json.parse(save(ExportFormat.JSON, evil("\u00ff\u0000\u0080")));
        Json.Obj proof = (Json.Obj) ((Json.Arr) ((Json.Obj) ((Json.Arr) root.map().get("findings")).items().get(0)).map().get("evidence")).items().get(0);
        byte[] back = Base64.getDecoder().decode(((Json.Str) proof.map().get("responseBase64")).value());
        assertArrayEquals(FakeSite.json("\u00ff\u0000\u0080").getBytes(StandardCharsets.ISO_8859_1), back);
    }

    @Test
    void csvHasHighlightNoteAndFalsePositive() throws IOException {
        String csv = save(ExportFormat.CSV, evil(BODY));
        assertTrue(csv.startsWith("\ufeffseverity,"));
        assertTrue(csv.endsWith("Red,\"Hỏi chủ API, =1+1\",yes\r\n"), csv);
    }

    @Test
    void spreadsheetsDontRunNamesAsFormulas() {
        assertEquals("'=cmd", CsvExport.cell("=cmd"));
        assertEquals("\"a,\"\"b\"\"\"", CsvExport.cell("a,\"b\""));
    }

    @Test
    void copiedReportKeepsServerTextInsideItsBlocks() {
        String text = ReportText.of(List.of(evil(BODY)), engine);
        // ten co ba dau ` nen rao phai co bon
        assertTrue(text.startsWith("## ```` " + EVIL + " ````: Shows up \\<i\\>here\\</i\\>"), text);
        assertTrue(text.contains("````http\nGET /a?"), text);
        assertTrue(text.contains("````diff\n"), text);
        assertTrue(text.contains("- Note: Hỏi chủ API, =1+1") && text.contains("- Marked as a false positive"), text);
    }
}
