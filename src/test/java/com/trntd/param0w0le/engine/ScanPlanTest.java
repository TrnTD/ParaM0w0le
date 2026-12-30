package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.trntd.param0w0le.model.ScanKind.COOKIE;
import static com.trntd.param0w0le.model.ScanKind.HEADER;
import static com.trntd.param0w0le.model.ScanKind.QUERY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanPlanTest {

    private final FakeSite site = new FakeSite(r -> FakeSite.json("{\"a\":1}"));
    private final Lab lab = new Lab(site).words("debug");
    private final ScanPlan plan = lab.engine.plan();
    private final ApiEntry a = add("GET", "/a");
    private final ApiEntry b = add("GET", "/b");

    private ApiEntry add(String method, String path) {
        return lab.engine.add(List.of(new Exchange(Lab.get(path).withMethod(method), Resp.none())), List.of()).added().get(0);
    }

    private static List<JobState> states(ApiEntry a) { return a.jobs().stream().map(ScanJob::state).toList(); }

    @Test
    void tickingSendsNothingUntilStartOnThatApi() throws Exception {
        lab.engine.start();
        plan.tick(List.of(a, b), QUERY);
        lab.engine.wake();
        lab.set("canary", "zz");
        Thread.sleep(80);
        assertEquals(0, site.seen.size());
        assertEquals(List.of(JobState.READY), states(a));
        plan.start(List.of(a));
        lab.await();
        assertEquals(List.of(JobState.DONE), states(a));
        assertEquals(List.of(JobState.READY), states(b));
        assertTrue(site.seen.stream().noneMatch(r -> r.path().equals("/b")));
    }

    @Test
    void scansRunInTheOrderTheyWereTicked() {
        plan.tick(List.of(a), HEADER);
        plan.tick(List.of(a), COOKIE);
        plan.tick(List.of(a), QUERY);
        assertEquals(List.of(HEADER, COOKIE, QUERY), a.kinds());
        plan.move(a, QUERY, -1);
        assertEquals(List.of(HEADER, QUERY, COOKIE), a.kinds());
        plan.move(a, HEADER, -1);
        assertEquals(List.of(HEADER, QUERY, COOKIE), a.kinds());
        plan.start(List.of(a));
        lab.await();
        List<ScanKind> ran = lab.engine.requests().since(0).added().stream().map(r -> r.kind()).distinct().toList();
        assertEquals(List.of(HEADER, QUERY, COOKIE), ran);
    }

    @Test
    void anApprovedDeleteIsNotAskedAboutAgain() {
        ApiEntry d = add("DELETE", "/a/1");
        plan.tick(List.of(d), QUERY);
        assertEquals("", d.holdReason());
        plan.start(List.of(d));
        assertTrue(d.holdReason().contains("DELETE"));
        assertEquals(0, site.seen.size());
        lab.engine.pause(d, false);
        lab.await();
        plan.tick(List.of(d), HEADER);
        plan.start(List.of(d));
        lab.await();
        assertEquals(List.of(JobState.DONE, JobState.DONE), states(d));
    }

    @Test
    void ownSettingsReachOnlyThatApi() {
        lab.settings.set(List.of(a), QUERY, "force bucketsize", 1);
        assertEquals(1, lab.settings.forApi(a, QUERY).number("force bucketsize"));
        assertEquals(-1, lab.settings.forApi(b, QUERY).number("force bucketsize"));
        assertEquals(1, a.own().count(QUERY));
        lab.settings.set(List.of(a), QUERY, "force bucketsize", -1);
        assertEquals(0, a.own().count(), "a value equal to the default is not its own");
    }

    @Test
    void copyReplacesTheSetupAndStartsNothing() {
        plan.tick(List.of(b), COOKIE);
        plan.tick(List.of(a), HEADER);
        plan.tick(List.of(a), QUERY);
        lab.settings.set(List.of(a), HEADER, "confirmations", 9);
        SetupBefore was = SetupBefore.of(lab.engine, List.of(b));
        plan.copy(a, List.of(a, b), (x, k) -> k != QUERY);
        assertEquals(List.of(HEADER), b.kinds());
        assertEquals(List.of(JobState.READY), states(b));
        assertEquals(9, lab.settings.forApi(b, HEADER).number("confirmations"));
        assertEquals(List.of(HEADER, QUERY), a.kinds());
        was.undo(lab.engine);
        assertEquals(List.of(COOKIE), b.kinds());
        assertEquals(0, b.own().count());
        assertEquals(0, site.seen.size());
    }

    @Test
    void undoNeverThrowsAwayAScanThatRan() {
        SetupBefore was = SetupBefore.of(lab.engine, List.of(a));
        plan.tick(List.of(a), QUERY);
        plan.start(List.of(a));
        lab.await();
        plan.tick(List.of(a), HEADER);
        was.undo(lab.engine);
        assertEquals(List.of(QUERY), a.kinds());
        ScanJob done = a.job(QUERY);
        SetupBefore full = SetupBefore.of(lab.engine, List.of(a));
        plan.untick(List.of(a), QUERY);
        full.undo(lab.engine);
        assertSame(done, a.job(QUERY));
    }
}
