package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.engine.GroupsBefore;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.setup.Setup;

import java.util.List;
import java.util.function.Consumer;

/** Moi viec voi nhom API. Viec nao doi cach xep nhom thi hoan tac duoc. */
final class GroupActions {

    private final UiState state;
    private final Groups groups;
    private final ApiActions apis;
    private final Setup setup;
    final Runs runs;
    /** Mo o sua ten cho nhom vua tao. */
    private Consumer<ApiGroup> naming = g -> { };

    GroupActions(UiState state, ApiActions apis, Setup setup) {
        this.state = state;
        this.groups = state.engine.groups();
        this.apis = apis;
        this.setup = setup;
        this.runs = new Runs(state, setup);
    }

    void naming(Consumer<ApiGroup> open) { naming = open; }

    /** Tra ve false neu khong co gi doi, khi do cung khong co gi de hoan tac. */
    private boolean change(String what, Runnable todo) {
        GroupsBefore was = groups.before();
        todo.run();
        boolean changed = !was.same();
        if (changed) {
            state.undo.push(what, () -> {
                was.undo();
                state.refresh();
            });
        }
        state.refresh();
        return changed;
    }

    /** which: theo thu tu se chay. */
    void create(List<ApiEntry> which) {
        if (which.isEmpty()) return;
        String host = which.get(0).req().service().origin();
        state.table.sort = null;
        ApiGroup[] made = new ApiGroup[1];
        change("Group " + ApiActions.name(which), () -> made[0] = groups.create(host, groups.freeName(host), which));
        state.ticked.clear();
        state.refresh();
        naming.accept(made[0]);
    }

    /** Nhom trong, dat ten truoc roi them API sau. Lam duoc ca khi chua co API nao. */
    void fresh() {
        String host = state.host();
        ApiGroup[] made = new ApiGroup[1];
        change("New group", () -> made[0] = groups.create(host, groups.freeName(host), List.of()));
        naming.accept(made[0]);
    }

    void into(ApiGroup g, List<ApiEntry> which, ApiEntry before) {
        if (change("Move " + ApiActions.name(which) + " to " + g.name(), () -> groups.put(g, which, before))) state.ticked.clear();
        state.table.folded.remove(g);
        if (which.size() == 1) state.select(which.get(0)); else state.refresh();
    }

    /** Chay som hon (by = -1) hoac muon hon (by = 1). */
    void step(ApiGroup g, ApiEntry a, int by) {
        List<ApiEntry> all = groups.members(g);
        int at = all.indexOf(a) + (by < 0 ? -1 : 2);
        change("Move " + ApiActions.name(List.of(a)), () -> groups.put(g, List.of(a), at < all.size() ? all.get(Math.max(0, at)) : null));
    }

    void leave(List<ApiEntry> which) {
        if (change("Take " + ApiActions.name(which) + " out of the group", () -> groups.leave(which))) state.ticked.clear();
        state.refresh();
    }

    void move(ApiGroup g, ApiGroup before) { change("Move " + g.name(), () -> groups.move(g, before)); }

    void rename(ApiGroup g, String name) {
        if (!name.isEmpty() && !name.equals(g.name())) change("Rename " + g.name(), () -> g.name(name));
    }

    void mode(ApiGroup g, ApiGroup.Mode m) { change("How " + g.name() + " runs", () -> groups.mode(g, m)); }

    void fail(ApiGroup g, ApiGroup.Fail f) { change("How " + g.name() + " runs", () -> g.fail(f)); }

    void drop(ApiGroup g) { change("Ungroup " + g.name(), () -> groups.drop(g)); }

    /** Xoa nhom cung moi API trong do. */
    void remove(ApiGroup g, List<ApiEntry> shown) {
        List<ApiEntry> all = groups.members(g);
        if (all.isEmpty()) change("Remove " + g.name(), () -> groups.drop(g)); else apis.remove(all, shown, () -> groups.cut(g));
    }

    /** Nut chinh cua nhom: Start, Pause, Resume hoac Run again. */
    void go(ApiGroup g) {
        List<ApiEntry> all = groups.members(g);
        switch (GroupState.of(state.engine, g).go()) {
            case PAUSE -> groups.pause(g);
            case RESUME -> {
                if (all.stream().noneMatch(a -> a.active() && a.paused())) start(g);
                else if (setup.maySendDeletes(all)) groups.resume(g);
            }
            case START, RETRY, AGAIN -> start(g);
            case NONE -> { }
        }
        state.refresh();
    }

    private void start(ApiGroup g) {
        // tu day da gui request, nen cac buoc chuan bi truoc do khong hoan tac nua
        state.undo.started();
        groups.start(g);
    }

    void stop(ApiGroup g) {
        groups.stop(g);
        state.refresh();
    }
}
