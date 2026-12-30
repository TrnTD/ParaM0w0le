package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.model.Tag;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Bo loc cua danh sach API. Trong cung mot nhom thi chi can dung mot muc, giua cac nhom thi phai dung het.
 * Vi du bam Not started va Failed: API chua chay hoac bi loi. Bam them High: chi con cai co ket qua High.
 */
final class ApiFilters {

    /** marks rong: mau nao cung duoc. noted: phai co ghi chu. */
    record Tagged(Set<Mark> marks, boolean noted) {

        boolean test(Tag t) { return (marks.isEmpty() || marks.contains(t.mark())) && !(noted && t.note().isEmpty()); }
    }

    /** Rong la tinh trang nao cung duoc. */
    final Set<Tally.Part> states = EnumSet.noneOf(Tally.Part.class);
    /** Rong la muc do nao cung duoc. */
    final Set<Severity> levels = EnumSet.noneOf(Severity.class);
    /** Phai co ket qua, muc do nao cung duoc. */
    boolean found;
    /** Null la khong loc. */
    ScanKind kind;
    Tagged tagged;
    /** Chu trong o tim, giu o day de con nguyen khi giao dien duoc dung lai. */
    String typed = "";

    boolean any() { return !states.isEmpty() || !levels.isEmpty() || found || kind != null || tagged != null || !typed.isBlank(); }

    void clear() {
        states.clear();
        levels.clear();
        found = false;
        kind = null;
        tagged = null;
        typed = "";
    }

    static <T> void flip(Set<T> set, T one) { if (!set.remove(one)) set.add(one); }

    /** Chon muc do cu the thi thoi loc "co ket qua", va nguoc lai, vi hai cai noi cung mot chuyen. */
    void flip(Severity s) {
        found = false;
        flip(levels, s);
    }

    void flipFound() {
        levels.clear();
        found = !found;
    }

    /** paused: ca extension dang tam dung. */
    boolean test(ApiEntry a, List<Finding> finds, boolean paused) {
        if (!states.isEmpty() && !states.contains(Tally.stage(a, paused))) return false;
        if (found && finds.isEmpty() || !levels.isEmpty() && finds.stream().noneMatch(f -> levels.contains(f.severity()))) return false;
        if (kind != null && a.job(kind) == null || tagged != null && !tagged.test(a.tag())) return false;
        String q = typed.strip().toLowerCase();
        return q.isEmpty() || (a.req().method() + " " + a.req().url() + " " + a.label() + "\n" + a.tag().note()).toLowerCase().contains(q);
    }
}
