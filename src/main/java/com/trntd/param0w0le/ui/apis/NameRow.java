package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.Marker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Mot ten trong tab "All names". */
record NameRow(ScanJob job, int index, String text, boolean found) {

    enum Want { ANY, FOUND, NO_EFFECT, NOT_TESTED }

    /** Cau hoi cua nguoi dung: tim chu gi, loai input nao, ket qua nao. */
    record Query(String text, ScanKind kind, Want want) implements Predicate<NameRow> {

        @Override
        public boolean test(NameRow n) {
            return switch (want) {
                case ANY -> true;
                case FOUND -> n.found;
                case NO_EFFECT -> !n.found && n.tested();
                case NOT_TESTED -> !n.found && !n.tested();
            };
        }
    }

    boolean tested() { return !job.isLate(text) && index < job.tested() || job.state() == JobState.DONE; }

    ScanKind kind() { return job.kind(); }

    /** Nhu nguoi dung doc duoc: "debug~true" la ten debug gui voi gia tri true. */
    String shown() { return text.contains("~") ? text.replaceFirst("~", " with value ") : text; }

    /** found: ten da tim thay cua tung scan, viet thanh "id|ten". Danh sach co the rat dai nen goi o luong khac. */
    static List<NameRow> read(List<ScanJob> jobs, Map<String, ?> found, Query q) {
        List<NameRow> out = new ArrayList<>();
        for (ScanJob j : jobs) {
            if (q.kind != null && q.kind != j.kind()) continue;
            List<String> names = j.names();
            for (int i = 0; i < names.size(); i++) {
                String n = names.get(i);
                if (!q.text.isEmpty() && !n.toLowerCase().contains(q.text)) continue;
                NameRow r = new NameRow(j, i, n, found.containsKey(key(j.kind(), n)));
                if (q.test(r)) out.add(r);
            }
        }
        out.sort(Comparator.comparing((NameRow n) -> !n.found).thenComparing(NameRow::kind).thenComparing(NameRow::text));
        return out;
    }

    static String key(ScanKind k, String entry) { return k.id + "|" + Marker.nameOf(entry); }
}
