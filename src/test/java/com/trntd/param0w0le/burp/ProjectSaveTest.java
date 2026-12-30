package com.trntd.param0w0le.burp;

import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.save.ProjectSave;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import burp.api.montoya.utilities.CompressionUtils;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dong Burp roi mo lai: danh sach, ket qua, danh dau va bang chung phai con nguyen. */
class ProjectSaveTest {

    private final FakeProject project = new FakeProject();
    private final EventLog log = new EventLog();
    private final Lab lab = new Lab(DemoSite.site()).words("debug").set("max bucketsize", 64);
    private final ProjectSave save;

    ProjectSaveTest() {
        FakeMontoya.install();
        save = on(lab.engine);
    }

    private ProjectSave on(ScanEngine engine) {
        return new ProjectSave(engine, lab.settings, new ProjectVault(project.data(), new Unpacker(Stub.of(CompressionUtils.class).make())), log);
    }

    private ScanEngine reopen() {
        Lab next = new Lab(DemoSite.site());
        on(next.engine).load();
        return next.engine;
    }

    private void scan() {
        lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY));
        lab.engine.start();
        lab.await();
    }

    private static String describe(Finding f) {
        return f.id() + f.api() + f.host() + f.kind() + f.name() + f.input() + f.severity() + f.title() + f.summary() + f.marker() + f.falsePositive()
                + f.tag().mark() + f.tag().note() + f.checks() + f.evidence().stream().map(e -> e.label() + e.exchange().req().text() + e.exchange().resp().text()).toList()
                + (f.normal() == null ? "" : f.normal().resp().text());
    }

    @Test
    void everythingComesBack() {
        scan();
        Finding first = lab.engine.findings().all().get(0);
        first.tag().mark(Mark.ORANGE);
        first.tag().note("Ask \"Bob\"\nngày mai");
        first.falsePositive(true);
        lab.engine.apis().get(1).tag().mark(Mark.BLUE);
        save.save();
        ScanEngine again = reopen();
        assertEquals(lab.engine.findings().all().stream().map(ProjectSaveTest::describe).sorted().toList(), again.findings().all().stream().map(ProjectSaveTest::describe).sorted().toList());
        assertEquals(lab.engine.apis().stream().map(a -> a.id() + a.label() + a.resp().text() + a.finished() + a.found()).toList(),
                again.apis().stream().map(a -> a.id() + a.label() + a.resp().text() + a.finished() + a.found()).toList());
        assertEquals(Mark.BLUE, again.apis().get(1).tag().mark());
        assertEquals(0, again.add(DemoSite.requests(), List.of()).added().size());
    }

    @Test
    void groupsComeBackButNoneStartsOnItsOwn() {
        List<ApiEntry> l = lab.engine.add(DemoSite.requests(), List.of(ScanKind.QUERY), false).added();
        lab.engine.pause();
        ApiGroup g = lab.engine.groups().create(Lab.SHOP.origin(), "Thanh toán \"1\"", List.of(l.get(4), l.get(0), l.get(2)));
        g.fail(ApiGroup.Fail.STOP);
        lab.engine.groups().create(Lab.SHOP.origin(), "Other", List.of(l.get(7)));
        lab.engine.remove(List.of(l.get(0)));
        lab.engine.groups().start(g);
        save.save();
        ScanEngine again = reopen();
        List<ApiGroup> back = again.groups().all();
        assertEquals(List.of("Thanh toán \"1\"", "Other"), back.stream().map(ApiGroup::name).toList());
        assertEquals(List.of(l.get(4).id(), l.get(2).id()), back.get(0).ids());
        assertEquals(ApiGroup.Fail.STOP, back.get(0).fail());
        assertFalse(back.get(0).going());
        assertFalse(again.running());
    }

    @Test
    void emptyGroupsComeBackEvenWithoutAnyApi() {
        lab.engine.groups().create(Lab.SHOP.origin(), "Orders", List.of());
        lab.engine.groups().create("", "Login", List.of());
        save.save();
        assertEquals(List.of("Orders", "Login"), reopen().groups().all().stream().map(ApiGroup::name).toList());
    }

    @Test
    void scansNotStartedYetTheirOrderAndOwnSettingsComeBack() {
        List<ApiEntry> added = lab.engine.add(DemoSite.requests(), List.of()).added();
        ApiEntry a = added.get(0);
        for (ScanKind k : List.of(ScanKind.HEADER, ScanKind.COOKIE, ScanKind.QUERY)) lab.engine.plan().tick(List.of(a), k);
        lab.settings.set(List.of(a), ScanKind.COOKIE, "confirmations", 9);
        lab.settings.set(List.of(a), ScanKind.COOKIE, "use basic wordlist", true);
        save.save();
        ApiEntry again = reopen().apis().get(0);
        assertEquals(List.of(ScanKind.HEADER, ScanKind.COOKIE, ScanKind.QUERY), again.kinds());
        assertTrue(again.jobs().stream().allMatch(j -> j.state() == JobState.READY));
        SettingsStore fresh = new SettingsStore();
        assertEquals(9, fresh.value(again, ScanKind.COOKIE, "confirmations"));
        assertEquals(true, fresh.value(again, ScanKind.COOKIE, "use basic wordlist"));
        assertEquals(5, fresh.value(again, ScanKind.HEADER, "confirmations"));
    }

    @Test
    void openingAProjectNeverSendsRequestsByItself() throws Exception {
        List<ApiEntry> added = lab.engine.add(DemoSite.requests().subList(0, 3), List.of(ScanKind.QUERY)).added();
        save.save();
        assertEquals(3, added.size());
        ScanEngine again = reopen();
        again.wake();
        Thread.sleep(100);
        assertTrue(again.apis().stream().allMatch(ApiEntry::paused));
        assertTrue(again.apis().get(0).holdReason().contains("Press Resume"));
        assertEquals(0, again.requests().size());
        again.pause(again.apis().get(0), false);
        for (int i = 0; i < 1_000 && !again.apis().get(0).finished(); i++) Thread.sleep(10);
        assertEquals(JobState.DONE, again.apis().get(0).job(ScanKind.QUERY).state());
        again.close();
    }

    @Test
    void onlyWhatChangedIsWritten() {
        scan();
        save.save();
        int writes = project.messageWrites.get();
        lab.engine.findings().all().get(0).tag().mark(Mark.RED);
        save.save();
        assertEquals(writes, project.messageWrites.get());
        ProjectSave next = on(lab.engine);
        next.save();
        assertTrue(project.messageWrites.get() > writes);
    }

    @Test
    void deletingRemovesItFromTheProjectAndUndoPutsItBack() {
        scan();
        save.save();
        var before = project.messages.keySet().stream().collect(Collectors.toSet());
        var gone = lab.engine.remove(List.copyOf(lab.engine.apis()));
        save.save();
        assertTrue(project.strings.isEmpty() && project.messages.isEmpty() && project.numbers.isEmpty());
        lab.engine.restore(gone);
        save.save();
        assertEquals(before, project.messages.keySet());
        lab.settings.set(null, "save in project", false);
        save.save();
        assertTrue(project.strings.isEmpty());
    }

    @Test
    void oneBrokenItemDoesNotLoseTheOthers() {
        scan();
        save.save();
        project.strings.put("api.2", "{broken");
        project.strings.put("find.99", "{\"api\":\"1\",\"kind\":\"query\",\"severity\":\"HUGE\"}");
        ScanEngine again = reopen();
        assertEquals(lab.engine.apis().size() - 1, again.apis().size());
        assertFalse(again.findings().all().isEmpty());
        assertTrue(log.snapshot().stream().anyMatch(e -> e.text().equals("Couldn't read 2 saved items in this project")), "warned");
    }
}
