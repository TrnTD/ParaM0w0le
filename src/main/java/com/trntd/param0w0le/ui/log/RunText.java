package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.model.ScanRun;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Mot lan scan noi gon trong mot cau, va mau cua cau do. tone = null la chu nhat, khong can de y. */
record RunText(String text, Tone tone, boolean bold) {

    private static final int FEW = 6;

    /** paused: API nay hoac ca scan dang bi tam dung. */
    static RunText of(LogRun r, boolean paused) {
        ScanRun s = r.scan();
        if (s == null) return event(r.last());
        RunText main = switch (s.state()) {
            case RUNNING, WAITING, READY -> new RunText((paused ? "Paused at " : "") + (int) Math.floor(s.progress() * 100) + "%" + found(s, ", "), paused ? Tone.AMBER : Tone.BLUE, true);
            case DONE -> done(s);
            case STOPPED -> new RunText("Stopped" + found(s, ", "), Tone.RED, false);
            case FAILED -> new RunText(s.reason() + found(s, ", "), Tone.RED, false);
            case SKIPPED -> new RunText("Skipped: " + s.reason(), null, false);
        };
        int warnings = r.count(LogLevel.WARNING);
        return warnings == 0 || !s.check().isEmpty() ? main : new RunText(main.text + ", " + Text.plural(warnings, "warning"), main.tone == null ? Tone.AMBER : main.tone, main.bold);
    }

    private static RunText event(LogEntry e) {
        boolean loud = e.level() == LogLevel.FOUND || e.level() == LogLevel.WARNING || e.level() == LogLevel.ERROR;
        return new RunText(e.text(), loud ? LevelTone.of(e.level()) : e.level() == LogLevel.INFO ? Tone.PLAIN : null, false);
    }

    private static RunText done(ScanRun s) {
        if (!s.check().isEmpty()) return s.found() > 0 ? new RunText(s.check() + " is still there", Tone.GREEN, true) : new RunText(s.check() + " didn't show up this time", null, false);
        return s.found() > 0 ? new RunText(found(s, ""), Tone.GREEN, true) : new RunText("Nothing found", null, false);
    }

    private static String found(ScanRun s, String before) {
        if (s.found() == 0) return "";
        List<String> names = s.names();
        String some = String.join(", ", names.subList(0, Math.min(FEW, names.size()))) + (names.size() > FEW ? " and " + (names.size() - FEW) + " more" : "");
        return before + String.format("%,d found", s.found()) + (names.isEmpty() ? "" : ": " + some);
    }

    static String requests(LogRun r) { return r.scan() == null ? "" : String.format("%,d", r.scan().requests()); }

    /** "< 1 s", "8 s", "1m 03s", "2h 05m". */
    static String took(LogRun r) {
        if (r.scan() == null) return "";
        long s = Math.round(r.scan().millis() / 1000.0);
        if (r.scan().millis() < 1000) return "< 1 s";
        return s < 60 ? s + " s" : s < 3600 ? String.format("%dm %02ds", s / 60, s % 60) : String.format("%dh %02dm", s / 3600, s / 60 % 60);
    }
}
