package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.SpreadRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Upright;

import javax.swing.BorderFactory;
import java.awt.Component;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hang tren bang API. Tu trai sang: tim, API dang o tinh trang nao, tim thay gi, co scan nao, co danh dau gi.
 * Bam mot muc de loc, bam lan nua de thoi. Nut New group luon o cuoi hang, hang hep thi bo loc xuong dong con nut dung yen.
 */
final class ApiBar extends Stack {

    private static final List<Tally.Part> ORDER = List.of(Tally.Part.IDLE, Tally.Part.RUN, Tally.Part.WAIT, Tally.Part.DONE, Tally.Part.NAP, Tally.Part.STOP, Tally.Part.FAIL);
    /** Nhung tinh trang it gap, khong co API nao thi an di cho gon. */
    private static final Set<Tally.Part> RARE = EnumSet.of(Tally.Part.NAP, Tally.Part.STOP, Tally.Part.FAIL);

    private final UiState state;
    private final Runnable onChange;
    final ApiFilters filters;
    final SearchField search;
    private final Map<Tally.Part, Chip> states = new EnumMap<>(Tally.Part.class);
    private final Chip found;
    private final Map<Severity, Chip> levels = new EnumMap<>(Severity.class);
    private final Picker<ScanKind> kind = new Picker<ScanKind>(this::picked).atMost(118);
    private final Picker<ApiFilters.Tagged> tagged = new Picker<>(this::picked);
    private final FlatButton all = new FlatButton("", this::clear).small();
    /** Dang tu dien lai o tim, khong phai nguoi dung go. */
    private boolean quiet;

    /** fresh: tao nhom trong. */
    ApiBar(UiState state, Runnable onChange, Runnable fresh) {
        this.state = state;
        this.onChange = onChange;
        filters = state.table.filters;
        search = new SearchField("Search path or note", 16, this::typed);
        List<Component> parts = new ArrayList<>(List.of(search, new Upright()));
        for (Tally.Part p : ORDER) {
            Chip c = new Chip(n -> new Dot(p, n == 0), () -> ApiFilters.flip(filters.states, p), this::changed);
            c.setToolTipText(tip(p));
            states.put(p, c);
            parts.add(c);
        }
        parts.add(new Upright());
        parts.add(found = new Chip(null, filters::flipFound, this::changed));
        found.setToolTipText("APIs with at least one find");
        for (Severity s : Severity.values()) {
            Chip c = new Chip(n -> new Bug(s, n == 0), () -> filters.flip(s), this::changed);
            c.setToolTipText("APIs with a find of severity " + s.label);
            c.getAccessibleContext().setAccessibleName(s.label);
            levels.put(s, c);
            parts.add(c);
        }
        parts.add(new Upright());
        kind.item("Any scan", null);
        for (ScanKind k : ScanKind.values()) kind.item(k.label, k);
        kind.setToolTipText("APIs that have this scan");
        tagged.item("Any highlight", null).item("With a note", new ApiFilters.Tagged(Set.of(), true))
                .item("Highlighted", new ApiFilters.Tagged(EnumSet.complementOf(EnumSet.of(Mark.NONE)), false));
        for (Mark m : Mark.values()) if (m != Mark.NONE) tagged.item(m.label, new ApiFilters.Tagged(Set.of(m), false));
        parts.addAll(List.of(kind.small(), tagged.small(), all));
        restore();
        setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(6, 11, 6, 14)));
        FlatButton group = new FlatButton("New group", FlatButton.Style.PRIMARY, fresh).small();
        group.setToolTipText("Make an empty group and name it. Drag APIs into it, or add them from anywhere in Burp");
        put(new SpreadRow(new ButtonRow(parts.toArray(Component[]::new)), new ButtonRow(group)).pinned(), 0);
    }

    private static String tip(Tally.Part p) {
        return switch (p) {
            case IDLE -> "APIs with no scans chosen, or with a scan that is waiting for you to press Start";
            case WAIT -> "APIs in line. They run by themselves";
            case NAP -> "APIs you paused, or that wait for your OK";
            case FAIL -> "APIs with a scan that failed";
            case STOP -> "APIs with a scan you stopped before the end";
            case RUN -> "APIs being scanned now";
            case DONE -> "APIs with every scan done";
        };
    }

    /** Dua bo loc dang nho len man hinh. */
    private void restore() {
        quiet = true;
        kind.pick(filters.kind);
        tagged.pick(filters.tagged);
        String t = filters.typed;
        if (!t.equals(search.getText())) search.setText(t);
        quiet = false;
    }

    private void typed() {
        if (quiet) return;
        filters.typed = search.getText();
        changed();
    }

    private void picked() {
        filters.kind = kind.value();
        filters.tagged = tagged.value();
        changed();
    }

    private void changed() { onChange.run(); }

    void clear() {
        filters.clear();
        restore();
        changed();
    }

    boolean filtering() { return filters.any(); }

    void refresh(List<ApiEntry> all, List<ApiEntry> shown, Found finds) {
        boolean paused = state.engine.paused();
        Map<Tally.Part, Integer> n = new EnumMap<>(Tally.Part.class);
        for (ApiEntry a : all) n.merge(Tally.stage(a, paused), 1, Integer::sum);
        states.forEach((p, c) -> {
            boolean on = filters.states.contains(p);
            c.show(p.label(), n.getOrDefault(p, 0), on);
            c.setVisible(on || n.containsKey(p) || !RARE.contains(p));
        });
        found.show("With finds", (int) all.stream().filter(a -> finds.of(a) > 0).count(), filters.found);
        levels.forEach((s, c) -> c.show("", (int) all.stream().filter(a -> finds.list(a).stream().anyMatch(f -> f.severity() == s)).count(), filters.levels.contains(s)));
        this.all.text("Show all " + all.size());
        this.all.setVisible(filters.any() && !shown.isEmpty());
    }
}
