package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.ScanRun;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.kit.Tone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moi lan scan phai noi ro trong mot cau la da ra sao. */
class RunTextTest {

    private final Lab lab = new Lab(DemoSite.site());
    private final ApiEntry api = lab.engine.add(List.of(DemoSite.requests().get(0)), List.of()).added().get(0);
    private final EventLog log = new EventLog();
    private final RunBook book = new RunBook(log);

    @AfterEach
    void close() { lab.engine.close(); }

    private LogRun row(ScanRun run, LogLevel... levels) {
        log.add(LogLevel.INFO, run, "Started", 0);
        for (LogLevel l : levels) log.add(l, run, "a line", 0);
        book.pull();
        return book.runs().get(book.runs().size() - 1);
    }

    private RunText ended(ScanJob job, JobState state, String why, LogLevel... levels) {
        ScanRun run = new ScanRun(api, job);
        job.finish(state, why);
        run.end();
        return RunText.of(row(run, levels), false);
    }

    @Test
    void aRunningScanFollowsItsJobAndKeepsTheNumbersAfterItEnds() {
        ScanJob job = new ScanJob(ScanKind.HEADER);
        job.state(JobState.RUNNING);
        job.total(200);
        job.addTested(83);
        for (int i = 0; i < 7; i++) job.addRequest();
        ScanRun run = new ScanRun(api, job);
        LogRun r = row(run);
        assertTrue(r.running());
        assertEquals(new RunText("41%", Tone.BLUE, true), RunText.of(r, false));
        assertEquals(new RunText("Paused at 41%", Tone.AMBER, true), RunText.of(r, true));
        assertEquals("7", RunText.requests(r));
        job.finish(JobState.STOPPED, "Stopped");
        run.end();
        assertFalse(r.running());
        assertEquals("Stopped", RunText.of(r, true).text());
        // ScanJob co the om rat nhieu ten nen da bi bo, chi con vai con so
        job.addRequest();
        assertEquals("7", RunText.requests(r));
    }

    @Test
    void everyEndingHasItsOwnWordsAndColour() {
        assertEquals(new RunText("Nothing found", null, false), ended(new ScanJob(ScanKind.QUERY), JobState.DONE, ""));
        assertEquals(new RunText("Nothing found, 2 warnings", Tone.AMBER, false), ended(new ScanJob(ScanKind.QUERY), JobState.DONE, "", LogLevel.WARNING, LogLevel.WARNING));
        assertEquals(new RunText("No answer", Tone.RED, false), ended(new ScanJob(ScanKind.QUERY), JobState.FAILED, "No answer"));
        assertEquals("Skipped: Same as another API", ended(new ScanJob(ScanKind.QUERY), JobState.SKIPPED, "Same as another API").text());
        assertEquals("debug didn't show up this time", ended(ScanJob.check(ScanKind.QUERY, "debug"), JobState.DONE, "").text());
    }

    @Test
    void linesOfTwoScansAtOnceDontMixAndADeletedOneComesBackInPlace() {
        ScanRun a = new ScanRun(api, new ScanJob(ScanKind.QUERY));
        ScanRun b = new ScanRun(api, new ScanJob(ScanKind.HEADER));
        log.add(LogLevel.INFO, a, "a1", 0);
        log.add(LogLevel.INFO, b, "b1", 0);
        log.add(LogLevel.INFO, a, "a2", 0);
        log.add(LogLevel.INFO, b, "b2", 0);
        log.info("event");
        book.pull();
        assertEquals(List.of(2, 2, 1), book.runs().stream().map(r -> r.lines().size()).toList());
        var gone = log.remove(List.copyOf(book.runs().get(0).lines()));
        assertTrue(book.pull());
        assertEquals(List.of(b), book.runs().stream().map(LogRun::scan).filter(x -> x != null).toList());
        log.restore(gone);
        book.pull();
        assertEquals(List.of("a1", "a2"), book.runs().get(0).lines().stream().map(e -> e.text()).toList());
        assertTrue(book.runs().get(1).contains("headers") && !book.runs().get(1).contains("a1"));
        assertFalse(book.pull());
    }
}
