package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Chu ngan noi mot scan dang the nao, va ca dong tom tat cho mot API. */
public final class ScanWords {

    /** Qua so nay thi chi dem scan, khong ke ten. */
    private static final int FEW = 3;
    private static final Set<JobState> LOUD = Set.of(JobState.RUNNING, JobState.FAILED);
    private static final String TIMEOUTS = ", finding timeouts";
    private static final Found NONE = new Found(List.of());

    private ScanWords() { }

    public static int percent(ScanJob j) { return (int) Math.floor(j.progress() * 100); }

    /** Het danh sach roi, chi con tim ten nao lam server khong tra loi. */
    static boolean lastPart(ScanJob j) { return j.lateCount() > 0 && j.tested() >= j.total(); }

    private static Span plain(String text) { return new Span(text, Palette.now().ink(), true); }

    /** paused: ca extension dang tam dung. */
    public static Span word(ApiEntry a, ScanJob j, Found found, boolean paused) {
        return switch (j.state()) {
            case READY -> Span.soft("not started");
            case WAITING -> ApiActions.held(a) ? plain("on hold") : a.paused() ? plain("paused")
                    : Span.soft(a.running() != null ? "next" : "waiting its turn");
            case RUNNING -> a.paused() || paused ? plain("paused at " + percent(j) + "%") : Span.of(percent(j) + "%" + (lastPart(j) ? TIMEOUTS : ""), Tone.BLUE, true);
            case FAILED -> Span.of("failed", Tone.RED, true);
            case STOPPED -> plain("stopped");
            case SKIPPED -> Span.soft("skipped");
            case DONE -> found.of(a, j.kind()) > 0 ? Span.of(found.of(a, j.kind()) + " found", Tone.ROSE, true) : Span.of("done", Tone.GREEN, false);
        };
    }

    /**
     * Vi du "Body params, Headers done, Cookies 40%". Scan cung tinh trang thi gom lai.
     * after: so thu tu cua API phai xong truoc trong nhom, 0 neu khong phai cho ai.
     */
    public static List<Span> summary(ApiEntry a, boolean paused, int after) {
        List<ScanJob> all = List.copyOf(a.jobs());
        if (all.isEmpty()) return List.of(plain("Not started"), Span.soft(", no scans chosen"));
        // chua scan nao chay thi noi dieu do truoc, khong de nam o cuoi dong bi cat mat
        if (all.stream().allMatch(j -> j.state() == JobState.READY)) return List.of(plain("Not started"), Span.soft(": " + names(all)));
        Map<String, List<ScanJob>> by = new LinkedHashMap<>();
        Map<String, Span> words = new LinkedHashMap<>();
        for (ScanJob j : all) {
            Span w = brief(a, j, paused, after);
            by.computeIfAbsent(w.text(), k -> new ArrayList<>()).add(j);
            words.putIfAbsent(w.text(), w);
        }
        List<Span> out = new ArrayList<>();
        // cot hep thi doan cuoi bi cat, nen scan dang chay va scan loi dung truoc, roi toi scan chua chay
        by.entrySet().stream().sorted(Comparator.comparing(e -> rank(e.getValue()))).forEach(e -> {
            List<ScanJob> l = e.getValue();
            out.add(new Span((out.isEmpty() ? "" : ", ") + names(l) + " ", Palette.now().ink(), false));
            out.add(words.get(e.getKey()));
        });
        int own = a.own().count();
        if (own > 0) out.add(Span.soft(", " + Text.plural(own, "own setting")));
        return out;
    }

    private static int rank(List<ScanJob> l) {
        return l.stream().anyMatch(j -> LOUD.contains(j.state())) ? 0 : l.stream().anyMatch(j -> j.state() == JobState.READY) ? 1 : 2;
    }

    /** Nhieu scan qua thi chi dem, dua chuot vao se thay ten tung cai. */
    private static String names(List<ScanJob> l) { return l.size() > FEW ? l.size() + " scans" : l.stream().map(j -> j.kind().label).collect(Collectors.joining(", ")); }

    private static Span brief(ApiEntry a, ScanJob j, boolean paused, int after) {
        return switch (j.state()) {
            case DONE, SKIPPED -> Span.of("done", Tone.GREEN, false);
            case READY -> plain("not started");
            case WAITING -> a.paused() || after == 0 ? word(a, j, NONE, paused) : Span.soft("after " + after);
            // dang tim ten bi timeout thi thanh ben duoi da noi
            case RUNNING -> a.paused() || paused ? word(a, j, NONE, paused) : Span.of(percent(j) + "%", Tone.BLUE, true);
            default -> word(a, j, NONE, paused);
        };
    }

    /** Ten tung scan kem tinh trang, cho dong nhac khi dua chuot vao. */
    static String full(ApiEntry a, Found found, boolean paused) {
        return a.jobs().stream().map(j -> j.kind().label + " " + word(a, j, found, paused).text()).collect(Collectors.joining(", "));
    }

    /** Chu dai nhat API nay co the hien, de cot khong nhay khi phan tram doi. */
    static String longest(ApiEntry a) {
        List<ScanJob> l = a.jobs();
        return l.size() > FEW ? "12 scans not started, Unkeyed params 100%" : l.stream().map(j -> j.kind().label + " 100%").collect(Collectors.joining(", "));
    }
}
