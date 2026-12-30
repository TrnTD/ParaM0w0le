package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static com.trntd.param0w0le.support.FakeSite.json;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanEngineTest {

    private final FakeSite site = new FakeSite(r -> json("{\"a\":1}"));

    private static Exchange x(String method, String path) { return new Exchange(Lab.get(path).withMethod(method), Resp.none()); }

    @Test
    void eachApiRunsOnlyItsOwnScans() {
        Lab lab = new Lab(site).words("debug");
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        ApiEntry b = lab.engine.add(List.of(x("GET", "/b")), List.of(ScanKind.HEADER, ScanKind.UNKEYED)).added().get(0);
        lab.engine.start();
        lab.await();
        assertEquals(List.of(ScanKind.QUERY), a.kinds());
        assertEquals(JobState.DONE, a.job(ScanKind.QUERY).state());
        assertEquals(JobState.DONE, b.job(ScanKind.HEADER).state());
        assertEquals(JobState.SKIPPED, b.job(ScanKind.UNKEYED).state());
        assertEquals("No params to check", b.job(ScanKind.UNKEYED).reason());
        assertTrue(site.seen.stream().filter(r -> r.path().equals("/a")).noneMatch(r -> r.header("debug") != null || r.header("x-debug") != null));
    }

    @Test
    void skipsSimilarRequestsButKeepsOtherPaths() {
        Lab lab = new Lab(site);
        AddResult r = lab.engine.add(List.of(x("GET", "/a?i=1"), x("GET", "/a?i=2"), x("POST", "/a"), x("GET", "/b")), List.of(ScanKind.QUERY));
        assertEquals(3, r.added().size());
        assertEquals(1, r.same());
    }

    @Test
    void deleteWaitsForTheUser() {
        Lab lab = new Lab(site).words("debug");
        ApiEntry d = lab.engine.add(List.of(x("DELETE", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.start();
        assertTrue(site.seen.isEmpty());
        assertTrue(d.holdReason().contains("DELETE"));
        assertTrue(!lab.engine.running(), "nothing is running while the only API is on hold");
        lab.engine.pause(d, false);
        lab.await();
        assertEquals(JobState.DONE, d.job(ScanKind.QUERY).state());
    }

    @Test
    void pauseStopsTrafficAndStopCancels() throws Exception {
        Lab lab = new Lab(site).words(IntStream.range(0, 400).mapToObj(i -> "w" + i).toArray(String[]::new));
        lab.set("force bucketsize", 1).set("per-thread throttle", 2);
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY, ScanKind.COOKIE)).added().get(0);
        lab.engine.start();
        Thread.sleep(150);
        lab.engine.pause();
        Thread.sleep(50);
        int sent = site.seen.size();
        Thread.sleep(100);
        assertEquals(sent, site.seen.size());
        lab.engine.start();
        Thread.sleep(80);
        assertTrue(site.seen.size() > sent);
        lab.engine.stop(a);
        lab.await();
        assertEquals(List.of(JobState.STOPPED, JobState.READY), a.jobs().stream().map(ScanJob::state).toList(), "what never ran is only ticked");
        lab.set("per-thread throttle", 0);
        lab.engine.plan().retry(List.of(a));
        lab.engine.plan().start(List.of(a));
        lab.await();
        assertTrue(a.jobs().stream().allMatch(j -> j.state() == JobState.DONE), lab.dump());
    }

    @Test
    void newWorkWaitsWhileTheUserHasPaused() throws Exception {
        Lab lab = new Lab(site).words("debug");
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of()).added().get(0);
        lab.engine.pause();
        lab.engine.assign(List.of(a), ScanKind.QUERY);
        lab.engine.wake();
        Thread.sleep(60);
        assertEquals(0, site.seen.size());
        lab.engine.start();
        lab.await();
        assertEquals(JobState.DONE, a.job(ScanKind.QUERY).state());
    }

    @Test
    void aFindCanBeCheckedAgainWithoutTheWholeList() {
        FakeSite reacts = new FakeSite(r -> json(FakeSite.param(r.query(), "debug") == null ? "{\"a\":1}" : "{\"a\":1,\"trace\":\"on\"}"));
        Lab lab = new Lab(reacts).words(IntStream.range(0, 300).mapToObj(i -> i == 7 ? "debug" : "w" + i).toArray(String[]::new));
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.start();
        lab.await();
        assertEquals(1, lab.engine.findings().all().size(), lab.dump());
        Finding f = lab.engine.findings().all().get(0);
        ScanJob main = a.job(ScanKind.QUERY);
        long sent = main.requests();
        int names = main.nameCount();
        ScanJob check = lab.engine.recheck(f);
        lab.await();
        assertEquals(1, lab.engine.findings().all().size());
        assertEquals(1, check.total());
        assertTrue(check.saw(f));
        assertSame(main, a.job(ScanKind.QUERY));
        assertEquals(sent, main.requests());
        assertEquals(names, main.nameCount());
        assertTrue(lab.dump().contains("debug is still there"), lab.dump());
    }

    @Test
    void checkingAgainNeverStopsAScanThatIsStillRunning() {
        FakeSite reacts = new FakeSite(r -> json(FakeSite.param(r.query(), "debug") == null ? "{\"a\":1}" : "{\"a\":1,\"trace\":\"on\"}"));
        Lab lab = new Lab(reacts).words(IntStream.range(0, 300).mapToObj(i -> i == 7 ? "debug" : "w" + i).toArray(String[]::new));
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.start();
        lab.await();
        Finding f = lab.engine.findings().all().get(0);
        lab.engine.restart(List.of(a));
        ScanJob main = a.job(ScanKind.QUERY);
        ScanJob one = lab.engine.recheck(f);
        ScanJob two = lab.engine.recheck(f);
        lab.await();
        assertEquals(List.of(JobState.DONE, JobState.DONE, JobState.DONE), List.of(main.state(), one.state(), two.state()));
        assertTrue(one.saw(f) && two.saw(f));
        assertEquals(1, a.all().count());
    }

    @Test
    void addingAndRemovingScansWhileRunning() {
        Lab lab = new Lab(site).words("debug");
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.assign(List.of(a), ScanKind.HEADER);
        lab.engine.unassign(List.of(a), ScanKind.QUERY);
        lab.engine.start();
        lab.await();
        assertEquals(List.of(ScanKind.HEADER), a.kinds());
    }

    @Test
    void routingRunsOncePerTarget() {
        Lab lab = new Lab(site).set("subdomains-builtin", false);
        List<ApiEntry> all = lab.engine.add(List.of(x("GET", "/a"), x("GET", "/b")), List.of(ScanKind.SSRF_EXPLOIT)).added();
        lab.engine.start();
        lab.await();
        assertEquals(1, all.stream().filter(a -> a.job(ScanKind.SSRF_EXPLOIT).state() == JobState.SKIPPED).count());
    }

    @Test
    void neverUsesMoreThreadsThanAllowed() throws Exception {
        Lab lab = new Lab(site).words("debug").set("thread pool size", 2).set("per-thread throttle", 3);
        lab.engine.add(IntStream.range(0, 12).mapToObj(i -> x("GET", "/p" + i)).toList(), List.of(ScanKind.QUERY));
        lab.engine.start();
        int max = 0;
        while (lab.engine.running()) {
            max = Math.max(max, lab.engine.activeThreads());
            Thread.sleep(1);
        }
        assertEquals(2, max);
        lab.await();
    }

    @Test
    void deadServerIsReportedAsFailed() throws Exception {
        Lab lab = new Lab(new FakeSite(r -> null));
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.start();
        while (lab.engine.running()) Thread.sleep(2);
        assertEquals("No answer from the server within 10 seconds", a.job(ScanKind.QUERY).reason());
    }

    @Test
    void undoingADeleteOnlyRestartsWhatWasUnfinished() {
        Lab lab = new Lab(site).words("debug");
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY, ScanKind.HEADER)).added().get(0);
        lab.engine.stop(List.of(a), ScanKind.QUERY);
        assertEquals(JobState.READY, a.job(ScanKind.QUERY).state());
        assertEquals(JobState.WAITING, a.job(ScanKind.HEADER).state());
        Removed gone = lab.engine.remove(List.of(a));
        assertTrue(lab.engine.apis().isEmpty());
        lab.engine.restore(gone);
        lab.await();
        assertEquals(List.of(a), lab.engine.apis());
        assertEquals(JobState.READY, a.job(ScanKind.QUERY).state());
        assertEquals(JobState.DONE, a.job(ScanKind.HEADER).state());
    }

    @Test
    void checkingAgainKeepsTheValueThatGoesWithTheName() {
        Lab lab = new Lab(new FakeSite(r -> json(r.target().contains("debug=x9") ? "{\"a\":1,\"trace\":[1,2]}" : "{\"a\":1}"))).words("debug~x9", "limit");
        ApiEntry a = lab.engine.add(List.of(x("GET", "/a")), List.of(ScanKind.QUERY)).added().get(0);
        lab.engine.start();
        lab.await();
        Finding f = lab.engine.findings().of(a.id()).get(0);
        assertEquals("debug", f.name());
        ScanJob again = lab.engine.recheck(f);
        lab.await();
        assertEquals("debug~x9", again.checkName());
        assertTrue(again.saw(f));
    }
}
