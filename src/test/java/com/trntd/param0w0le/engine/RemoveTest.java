package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoveTest {

    private final Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);

    @Test
    void removingAnApiCanBeUndone() {
        List<ApiEntry> added = lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY)).added();
        lab.engine.start();
        lab.await();
        List<ApiEntry> apis = List.copyOf(lab.engine.apis());
        List<Finding> finds = List.copyOf(lab.engine.findings().all());
        assertTrue(finds.size() > 2);
        Removed gone = lab.engine.remove(added.subList(0, 3));
        assertEquals(apis.size() - 3, lab.engine.apis().size());
        assertTrue(lab.engine.findings().all().size() < finds.size());
        lab.engine.restore(gone);
        lab.await();
        assertEquals(apis, List.copyOf(lab.engine.apis()));
        assertEquals(finds, List.copyOf(lab.engine.findings().all()));
        assertEquals(0, lab.engine.add(DemoSite.requests(), List.of()).added().size());
    }

    @Test
    void aRemovedFindIsReportedAgainOnlyWhenScannedAgain() {
        lab.run(Lab.get("/v2/orders"), ScanKind.QUERY);
        Finding f = lab.engine.findings().all().get(0);
        lab.engine.findings().remove(List.of(f));
        assertEquals(0, lab.engine.findings().all().size());
        lab.engine.restart(lab.engine.apis());
        lab.await();
        assertEquals(1, lab.engine.findings().all().size());
        lab.engine.findings().restore(List.of(f));
        assertEquals(1, lab.engine.findings().all().size());
    }

    @Test
    void undoWhileScanningRunsTheScanAgain() {
        List<ApiEntry> added = lab.engine.add(DemoSite.requests().subList(0, 4), List.of(ScanKind.QUERY, ScanKind.HEADER)).added();
        lab.engine.start();
        lab.engine.restore(lab.engine.remove(added));
        lab.await();
        assertTrue(added.stream().allMatch(ApiEntry::finished), lab.dump());
        assertTrue(added.stream().allMatch(a -> a.job(ScanKind.QUERY).state() == com.trntd.param0w0le.model.JobState.DONE), lab.dump());
    }
}
