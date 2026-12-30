package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nhom chay dung thu tu, va chi gui request khi nguoi dung bao. */
class GroupsTest {

    private static final String HOST = Lab.SHOP.origin();

    private final FakeSite site = DemoSite.site();
    private final Lab lab = new Lab(site).words("debug", "limit").set("thread pool size", 6);
    private final Groups groups = lab.engine.groups();
    private final List<ApiEntry> apis = lab.engine.add(DemoSite.requests().subList(0, 6), List.of(ScanKind.QUERY, ScanKind.HEADER), false).added();

    private ApiGroup group(int... which) { return groups.create(HOST, "Flow", java.util.stream.IntStream.of(which).mapToObj(apis::get).toList()); }

    /** Duong dan da goi, bo cac lan lap lien tiep. */
    private List<String> visited() {
        List<String> out = new ArrayList<>();
        for (Req r : site.seen) if (out.isEmpty() || !out.get(out.size() - 1).equals(r.path())) out.add(r.path());
        return out;
    }

    @Test
    void oneByOneFinishesEachApiBeforeTheNext() {
        ApiGroup g = group(3, 0, 2);
        assertTrue(site.seen.isEmpty(), "grouping sends nothing");
        groups.start(g);
        lab.await();
        assertEquals(List.of("/v2/cart", "/v2/orders", "/v2/products"), visited());
        assertFalse(g.going());
        assertEquals(JobState.READY, apis.get(1).jobs().get(0).state(), "other APIs stay as they were");
        groups.start(g);
        lab.await();
        assertEquals(List.of("/v2/cart", "/v2/orders", "/v2/products", "/v2/cart", "/v2/orders", "/v2/products"), visited(), "a finished group runs again from the start");
    }

    @Test
    void allAtOnceMixesTheApis() {
        ApiGroup g = group(3, 0, 2);
        groups.mode(g, ApiGroup.Mode.ALL);
        groups.start(g);
        lab.await();
        assertEquals(3, visited().stream().distinct().count());
        assertTrue(g.ids().stream().allMatch(i -> lab.engine.api(i).jobs().stream().allMatch(j -> j.state() == JobState.DONE)));
    }

    @Test
    void anApiMovedIntoARunningGroupRunsAndOneTakenOutStops() {
        lab.engine.pause();
        ApiGroup g = group(0, 1);
        groups.start(g);
        groups.put(g, List.of(apis.get(4)), apis.get(1));
        assertEquals(List.of(apis.get(0), apis.get(4), apis.get(1)), groups.members(g));
        assertTrue(GroupBook.scanning(apis.get(4)));
        assertSame(apis.get(0), groups.waitsFor(apis.get(4)));
        groups.leave(List.of(apis.get(1)));
        assertFalse(GroupBook.scanning(apis.get(1)));
        assertNull(groups.of(apis.get(1)));
        lab.engine.start();
        lab.await();
        assertEquals(List.of("/v2/orders", "/v2/users/me"), visited());
    }

    @Test
    void stopTheGroupWhenAScanFails() {
        for (ApiGroup.Fail f : ApiGroup.Fail.values()) {
            FakeSite broken = new FakeSite(r -> r.path().equals("/v2/orders") ? null : FakeSite.json("{}"));
            Lab l = new Lab(broken).words("debug");
            List<ApiEntry> on = l.engine.add(DemoSite.requests().subList(0, 2), List.of(ScanKind.QUERY), false).added();
            ApiGroup g = l.engine.groups().create(HOST, "Flow", on);
            g.fail(f);
            l.engine.groups().start(g);
            while (l.engine.running() || l.engine.activeThreads() > 0) Thread.onSpinWait();
            assertEquals(JobState.FAILED, on.get(0).jobs().get(0).state());
            assertEquals(f == ApiGroup.Fail.GO ? JobState.DONE : JobState.READY, on.get(1).jobs().get(0).state(), f.name());
            l.engine.close();
        }
    }

    @Test
    void undoPutsEverythingBack() {
        ApiGroup g = group(0, 1, 2);
        ApiGroup h = groups.create(HOST, "Other", List.of(apis.get(3)));
        GroupsBefore was = groups.before();
        assertTrue(was.same());
        groups.put(h, List.of(apis.get(0)), null);
        groups.move(h, g);
        g.name("Renamed");
        assertFalse(was.same());
        assertEquals(List.of(h, g), groups.on(HOST));
        was.undo();
        assertEquals(List.of(g, h), groups.on(HOST));
        assertEquals("Flow", g.name());
        assertEquals(List.of(apis.get(0), apis.get(1), apis.get(2)), groups.members(g));
    }

    @Test
    void removingAnApiAndUndoingKeepsItsPlace() {
        ApiGroup g = group(0, 1, 2);
        Removed r = lab.engine.remove(List.of(apis.get(1)));
        assertEquals(List.of(apis.get(0), apis.get(2)), groups.members(g));
        lab.engine.restore(r);
        assertEquals(apis.subList(0, 3), groups.members(g));
    }

    @Test
    void addingToAGroupMovesKnownApisAndWaitsForStart() {
        ApiGroup g = group(0);
        Req fresh = Lab.get("/v2/new");
        List<Exchange> all = List.of(new Exchange(apis.get(1).req(), Resp.none()), new Exchange(fresh, Resp.none()), new Exchange(apis.get(0).req(), Resp.none()));
        AddResult r = groups.add(all, List.of(ScanKind.QUERY), false, Into.group(g));
        assertEquals(1, r.added().size());
        assertEquals(List.of(apis.get(0), apis.get(1), r.added().get(0)), groups.members(g));
        assertTrue(site.seen.isEmpty());
        groups.add(all.subList(0, 1), List.of(), false, Into.fresh(""));
        assertEquals(List.of("Flow", "Group 1"), groups.on(HOST).stream().map(ApiGroup::name).toList());
    }

    @Test
    void editingTheRequestStartsItsScansOverOnTheNewOne() {
        groups.start(group(0));
        lab.await();
        int found = lab.engine.findings().of(apis.get(0).id()).size();
        assertFalse(lab.engine.edit(apis.get(0), new Exchange(apis.get(1).req(), Resp.none())), "already in the list");
        assertTrue(lab.engine.edit(apis.get(0), new Exchange(Lab.get("/v2/changed"), Resp.none())));
        assertEquals("/v2/changed", apis.get(0).req().path());
        assertTrue(apis.get(0).jobs().stream().allMatch(j -> j.state() == JobState.READY));
        assertEquals(found, lab.engine.findings().of(apis.get(0).id()).size());
        site.seen.clear();
        lab.engine.plan().start(List.of(apis.get(0)));
        lab.await();
        assertEquals(List.of("/v2/changed"), visited());
    }
}
