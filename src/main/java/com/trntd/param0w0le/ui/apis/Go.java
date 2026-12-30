package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.kit.RunIcon;

/** Viec cua nut dau trong cot Run luc nay. NONE: chua chon scan nao, bam thi mo Set up scans. */
enum Go {
    START("Start", RunIcon.PLAY), PAUSE("Pause", RunIcon.PAUSE), RESUME("Resume", RunIcon.PLAY),
    RETRY("Try again", RunIcon.AGAIN), AGAIN("Run again", RunIcon.AGAIN), NONE("Choose scans", RunIcon.CHOOSE);

    final String label;
    final RunIcon icon;

    Go(String label, RunIcon icon) {
        this.label = label;
        this.icon = icon;
    }

    static Go of(ApiEntry a) {
        if (a.active()) return a.paused() ? RESUME : PAUSE;
        if (a.jobs().isEmpty()) return NONE;
        if (!ScanPlan.broken(a).isEmpty()) return RETRY;
        return ScanPlan.ready(a).isEmpty() ? AGAIN : START;
    }

    /** START va RETRY cung la chay not nhung gi chua xong, nen tick nhieu API thi hai loai di chung. */
    boolean with(Go o) { return this == o || unfinished() && o.unfinished(); }

    private boolean unfinished() { return this == START || this == RETRY; }

    /** Khong con gi dang cho, viec tiep theo la chon scan. */
    boolean idle() { return this == NONE || this == AGAIN; }
}
