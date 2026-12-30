package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.setup.CopySetup;
import com.trntd.param0w0le.ui.setup.Setup;
import com.trntd.param0w0le.util.Text;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Menu chuot phai va phim tat cua bang API. Ap dung cho cac API da tick, khong tick gi thi cho API dang mo. */
final class ApiMenu {

    private final UiState state;
    private final ApiActions act;
    private final Setup setup;
    private final Supplier<List<ApiEntry>> shown;
    private final GroupActions groups;
    private final GroupMenu group;

    ApiMenu(UiState state, ApiActions act, Setup setup, GroupActions groups, GroupMenu group, Supplier<List<ApiEntry>> shown) {
        this.state = state;
        this.act = act;
        this.setup = setup;
        this.shown = shown;
        this.groups = groups;
        this.group = group;
    }

    private List<ApiEntry> on() { return state.chosen(); }

    private boolean any() { return !on().isEmpty(); }

    private boolean any(Predicate<ApiEntry> p) { return on().stream().anyMatch(p); }

    private boolean one() { return on().size() == 1; }

    /** "Stop" hoac "Stop 5 APIs". */
    private Supplier<String> text(String verb) { return () -> on().size() < 2 ? verb : verb + " " + Text.plural(on().size(), "API"); }

    void fill(RowMenu m, ApiGrid grid, Runnable open, Runnable names) {
        m.item(text("Set up scans"), "ENTER", this::any, open);
        m.item("Copy setup to...", null, () -> setup.canCopy(on()), () -> CopySetup.open(state, setup, on().get(0), grid));
        m.separator();
        m.submenu("Move to group", this::any, this::into);
        m.item("Take out of the group", null, () -> any(a -> state.engine.groups().of(a) != null), () -> groups.leave(on()));
        m.submenu("Its group", () -> one() && state.engine.groups().of(on().get(0)) != null, s -> {
            if (one() && state.engine.groups().of(on().get(0)) != null) group.items(state.engine.groups().of(on().get(0))).forEach(s::add);
        });
        m.separator();
        m.item("Send to Repeater", "control R", this::any, () -> act.toRepeater(on()));
        m.item("Send to Intruder", "control I", this::any, () -> act.toIntruder(on()));
        m.item("Show requests in Logger", null, this::one, () -> state.showRequests(on().get(0)));
        m.item("Names tested on this API", null, this::one, names);
        m.item(() -> one() ? "Copy URL" : "Copy URLs", "control C", this::any, () -> act.copyUrls(on()));
        m.item(() -> one() ? "Copy request" : "Copy requests", null, this::any, () -> act.copyRequests(on()));
        m.separator();
        m.highlight(this::any, k -> act.mark(on(), k));
        m.item(() -> any(a -> !a.tag().note().isEmpty()) ? "Edit note" : "Add note", "control M", this::any, () -> act.note(on()));
        m.separator();
        m.item("Tick every API shown", "control A", () -> !shown.get().isEmpty(), grid::tickAll);
        m.submenu("Remove many", () -> !state.here().isEmpty(), s -> many(s, shown.get()));
        m.item(() -> state.undo.isEmpty() ? "Undo" : "Undo: " + state.undo.next(), "control Z", () -> !state.undo.isEmpty(), state.undo::undo);
        m.separator();
        m.item(() -> one() ? "Remove from the list" : "Remove " + on().size() + " APIs from the list", "DELETE", this::any, () -> act.remove(on(), shown.get())).red();
    }

    private void into(JMenu m) {
        for (ApiGroup g : state.engine.groups().on(state.host())) {
            JMenuItem i = new JMenuItem();
            i.putClientProperty("html.disable", Boolean.TRUE);
            i.setText(g.name());
            i.setEnabled(!on().stream().allMatch(g::has));
            i.addActionListener(e -> groups.into(g, state.ticked.has(on().get(0)) ? state.ticked.inOrder(state.here()) : on(), null));
            m.add(i);
        }
        if (m.getItemCount() > 0) m.addSeparator();
        JMenuItem fresh = new JMenuItem(one() ? "New group with this API" : "New group with these APIs");
        fresh.addActionListener(e -> groups.create(state.ticked.has(on().get(0)) ? state.ticked.inOrder(state.here()) : on()));
        m.add(fresh);
    }

    private void many(JMenu m, List<ApiEntry> shown) {
        List<ApiEntry> all = state.here();
        Found found = new Found(state.engine.findings().all());
        Predicate<ApiEntry> over = a -> !a.jobs().isEmpty() && a.finished();
        add(m, "Finished", of(all, over));
        add(m, "Finished with no finds", of(all, over.and(a -> found.of(a) == 0)));
        add(m, "Failed or stopped", of(all, a -> !ScanPlan.broken(a).isEmpty()));
        if (shown.size() < all.size()) {
            add(m, "Shown by the filter", shown);
            add(m, "Hidden by the filter", of(all, a -> !shown.contains(a)));
        }
        m.addSeparator();
        add(m, "Everything on this host", all);
    }

    private static List<ApiEntry> of(List<ApiEntry> all, Predicate<ApiEntry> p) { return all.stream().filter(p).toList(); }

    private void add(JMenu m, String text, List<ApiEntry> which) {
        JMenuItem i = new JMenuItem(text + " (" + which.size() + ")");
        i.setEnabled(!which.isEmpty());
        i.addActionListener(e -> act.remove(which, shown.get()));
        m.add(i);
    }
}
