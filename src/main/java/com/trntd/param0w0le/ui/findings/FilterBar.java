package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.SearchField;

import java.awt.Component;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Cac o loc phia tren bang. */
final class FilterBar {

    private final UiState state;
    private final FindingsMemory memory;
    private final Runnable onChange;
    private boolean quiet;
    final SearchField search = new SearchField("Search name, API or note", 16, this::changed);
    final ApiPicker api;
    private final Picker<Severity> severity = new Picker<>(this::changed);
    private final Picker<ScanKind> kind = new Picker<>(this::changed);
    private final Picker<Set<Mark>> mark = new Picker<>(this::changed);
    private final FlatButton noted = new FlatButton("With a note", null);
    private final FlatButton wrong = new FlatButton("Show false positives", null);

    FilterBar(UiState state, FindingsMemory memory, Runnable onChange) {
        this.state = state;
        this.memory = memory;
        this.onChange = onChange;
        api = new ApiPicker(state, false, this::changed);
        severity.item("Any severity", null);
        for (Severity s : Severity.values()) severity.item(s.label, s);
        kind.item("Any scan", null).atMost(130);
        for (ScanKind k : ScanKind.values()) kind.item(k.label, k);
        mark.item("Any highlight", null).item("Highlighted", EnumSet.complementOf(EnumSet.of(Mark.NONE)));
        for (Mark m : Mark.values()) if (m != Mark.NONE) mark.item(m.label, Set.of(m));
        mark.item("Not highlighted", Set.of(Mark.NONE));
        for (FlatButton b : List.of(noted, wrong)) {
            b.addActionListener(e -> {
                b.on(!b.on());
                changed();
            });
        }
        show(memory.filter, memory.search);
        wrong.on(memory.filter.wrong());
    }

    Component[] parts() { return new Component[]{search, api, severity, kind, mark, noted, wrong}; }

    private void changed() {
        if (quiet) return;
        remember();
        onChange.run();
    }

    private void remember() {
        memory.filter = value();
        memory.search = search.getText();
    }

    FindingFilter value() { return new FindingFilter(search.query(), api.apiId(), severity.value(), kind.value(), mark.value(), noted.on(), wrong.on()); }

    private void show(FindingFilter f, String typed) {
        quiet = true;
        search.setText(typed);
        api.pick(f.apiId());
        severity.pick(f.severity());
        kind.pick(f.kind());
        mark.pick(f.marks());
        noted.on(f.noted());
        quiet = false;
    }

    /** Goi moi lan ve lai: chi cho chon nhung API co ket qua. API dang loc bi xoa thi bo loc do. */
    void refresh(List<Finding> all) {
        Set<Integer> has = new HashSet<>();
        for (Finding f : all) has.add(f.apiId());
        List<ApiEntry> from = state.engine.apis().stream().filter(a -> has.contains(a.id())).toList();
        if (api.refresh(from)) remember();
        wrong(all);
    }

    /** So tren nut la so ket qua se hien them khi bam. */
    private void wrong(List<Finding> all) {
        FindingFilter now = value();
        long n = all.stream().filter(f -> f.falsePositive() && now.matches(f)).count();
        wrong.text(n == 0 ? "Show false positives" : "Show false positives (" + n + ")");
    }

    /** Bo moi dieu kien, tru viec hien false positive vi do khong phai la an bot. */
    void clear() {
        show(FindingFilter.ALL, "");
        changed();
    }

    void onlyApi(int id) {
        api.pick(id);
        changed();
    }

    void only(ScanKind k) {
        kind.pick(k);
        changed();
    }

    void only(Severity s) {
        severity.pick(s);
        changed();
    }
}
