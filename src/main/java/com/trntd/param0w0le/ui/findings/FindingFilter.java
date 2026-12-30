package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;

import java.util.Set;
import java.util.function.Predicate;

/** Dieu kien loc bang. Null, hoac apiId = 0, nghia la khong loc theo muc do. */
record FindingFilter(String query, int apiId, Severity severity, ScanKind kind, Set<Mark> marks, boolean noted, boolean wrong) implements Predicate<Finding> {

    static final FindingFilter ALL = new FindingFilter("", 0, null, null, null, false, false);

    @Override
    public boolean test(Finding f) { return (wrong || !f.falsePositive()) && matches(f); }

    /** Chua tinh viec an false positive. */
    boolean matches(Finding f) {
        return (apiId == 0 || apiId == f.apiId())
                && (severity == null || severity == f.severity())
                && (kind == null || kind == f.kind())
                && (marks == null || marks.contains(f.tag().mark()))
                && (!noted || !f.tag().note().isEmpty())
                && (query.isEmpty() || (f.name() + " " + f.api() + " " + f.title() + " " + f.tag().note()).toLowerCase().contains(query));
    }

    /** Nguoi dung dang loc bot thu gi do. */
    boolean active() { return apiId != 0 || severity != null || kind != null || marks != null || noted || !query.isEmpty(); }
}
