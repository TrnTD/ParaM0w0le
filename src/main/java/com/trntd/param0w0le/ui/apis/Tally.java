package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Ring;
import com.trntd.param0w0le.util.Text;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Dem scan theo tinh trang, cho vong tron tien do va chu ben canh. none: so API chua chon scan nao. */
record Tally(Map<Tally.Part, Integer> parts, int all, int none) {

    enum Part {
        DONE("done", 0x157347, 0x5fd49a), RUN("running", 0x1d4fd7, 0x85a9ff), WAIT("waiting", 0x8fa8ee, 0x647dc6), NAP("paused", 0x645f70, 0xcfcad9),
        STOP("stopped", 0x645f70, 0xcfcad9), FAIL("failed", 0xb81c1c, 0xff8577), IDLE("not started", 0xa39eb3, 0x7d798c);

        final String word;
        private final Color light;
        private final Color dark;

        Part(String word, int light, int dark) {
            this.word = word;
            this.light = new Color(light);
            this.dark = new Color(dark);
        }

        String label() { return Text.capital(word); }

        Color color() { return Palette.now().isDark() ? dark : light; }
    }

    /** paused: ca extension dang tam dung. */
    static Tally of(Collection<ApiEntry> apis, boolean paused) {
        Map<Part, Integer> n = new EnumMap<>(Part.class);
        int all = 0;
        int none = 0;
        for (ApiEntry a : apis) {
            if (a.jobs().isEmpty()) none++;
            for (ScanJob j : a.jobs()) {
                n.merge(part(a, j.state(), paused), 1, Integer::sum);
                all++;
            }
        }
        return new Tally(n, all, none);
    }

    /** Ca API dang o tinh trang nao, moi API chi mot. Dung chung cho cham o moi dong va cho bo loc, nen hai cho luon khop nhau. */
    static Part stage(ApiEntry a, boolean paused) {
        if (a.running() != null) return part(a, JobState.RUNNING, paused);
        if (a.active()) return part(a, JobState.WAITING, paused);
        if (has(a, JobState.FAILED)) return Part.FAIL;
        if (has(a, JobState.STOPPED)) return Part.STOP;
        return a.jobs().isEmpty() || has(a, JobState.READY) ? Part.IDLE : Part.DONE;
    }

    private static boolean has(ApiEntry a, JobState s) { return a.jobs().stream().anyMatch(j -> j.state() == s); }

    static Part part(ApiEntry a, JobState s, boolean paused) {
        return switch (s) {
            case DONE, SKIPPED -> Part.DONE;
            case FAILED -> Part.FAIL;
            case STOPPED -> Part.STOP;
            case READY -> Part.IDLE;
            case WAITING -> a.paused() ? Part.NAP : Part.WAIT;
            case RUNNING -> a.paused() || paused ? Part.NAP : Part.RUN;
        };
    }

    int count(Part p) { return parts.getOrDefault(p, 0); }

    /** Chi tinh scan da xong. API chua chon scan van la viec chua lam, nen con no thi khong bao gio du 100. */
    int percent() { return all == 0 ? 0 : count(Part.DONE) * 100 / (all + none); }

    /** "2 done, 1 running, 6 waiting". */
    String words() { return parts.entrySet().stream().map(e -> e.getValue() + " " + e.getKey().word).collect(Collectors.joining(", ")); }

    List<Ring.Part> ring() {
        List<Ring.Part> out = new ArrayList<>();
        for (Part p : Part.values()) {
            int n = count(p) + (p == Part.IDLE ? none : 0);
            if (n > 0) out.add(new Ring.Part(p.color(), n));
        }
        return out;
    }
}
