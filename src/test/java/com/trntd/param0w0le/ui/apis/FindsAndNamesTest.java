package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.trntd.param0w0le.support.Desk.ui;
import static com.trntd.param0w0le.support.Desk.until;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FindsAndNamesTest {

    @Test
    void testingANameAgainKeepsTheFullListOfNames() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ApiEntry a = d.apis.get(0);
            ScanJob full = a.job(ScanKind.QUERY);
            int names = full.names().size();
            assertTrue(names > 3);
            Retests[] r = new Retests[1];
            ui(() -> {
                r[0] = new Retests(d.state, d.tab);
                r[0].start(a, ScanKind.QUERY, List.of("debug", "limit"));
                assertSame(full, a.job(ScanKind.QUERY));
            });
            until(() -> !r[0].busy());
            assertSame(full, a.job(ScanKind.QUERY));
            assertEquals(names, a.job(ScanKind.QUERY).names().size());
            assertEquals(Retests.Result.YES, r[0].result(a, ScanKind.QUERY, "debug"));
            assertEquals(Retests.Result.NO, r[0].result(a, ScanKind.QUERY, "limit"));
        }
    }

    @Test
    void namesCanBeSearchedFilteredAndExported() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY, ScanKind.HEADER)) {
            List<ScanJob> jobs = List.copyOf(d.apis.get(0).jobs());
            Map<String, Object> found = Map.of(NameRow.key(ScanKind.QUERY, "debug"), 1);
            List<NameRow> all = NameRow.read(jobs, found, new NameRow.Query("", null, NameRow.Want.ANY));
            assertEquals("debug", all.get(0).text());
            assertEquals(1, NameRow.read(jobs, found, new NameRow.Query("", null, NameRow.Want.FOUND)).size());
            assertEquals(all.size() - 1, NameRow.read(jobs, found, new NameRow.Query("", null, NameRow.Want.NO_EFFECT)).size());
            assertTrue(NameRow.read(jobs, found, new NameRow.Query("lim", ScanKind.HEADER, NameRow.Want.ANY)).stream().allMatch(n -> n.kind() == ScanKind.HEADER));
            String csv = NamesCsv.text("GET /a,b", all.subList(0, 1), n -> "Found");
            assertEquals("name,input,result,api\r\ndebug,Query params,Found,\"GET /a,b\"\r\n", csv);
            ScanJob evil = new ScanJob(ScanKind.QUERY);
            assertTrue(NamesCsv.text("x", List.of(new NameRow(evil, 0, "=cmd()", false)), n -> "").contains("\r\n'=cmd()"));
            assertFalse(csv.contains("null"));
        }
    }
}
