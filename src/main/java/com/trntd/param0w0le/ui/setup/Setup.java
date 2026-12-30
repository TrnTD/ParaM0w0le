package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.engine.SetupBefore;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.OwnNames;
import com.trntd.param0w0le.settings.Level;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.apis.ApiActions;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * Moi viec ve scan cua cac API dang lam: tick, thu tu, cai dat rieng, chay, dung.
 * Doi phan chuan bi thi hoan tac duoc va khong bao gio tu gui request. Khong hien thong bao, man hinh tu noi.
 */
public final class Setup {

    private final UiState state;
    private final ScanPlan plan;
    private final ApiActions.Ask ask;

    public Setup(UiState state, JComponent near) { this(state, ApiActions.Ask.dialog(near)); }

    public Setup(UiState state, ApiActions.Ask ask) {
        this.state = state;
        this.plan = state.engine.plan();
        this.ask = ask;
    }

    private void change(String what, List<ApiEntry> on, Runnable todo) {
        SetupBefore was = SetupBefore.of(state.engine, on);
        todo.run();
        state.undo.setup(what + " " + ApiActions.name(on), () -> {
            was.undo(state.engine);
            state.refresh();
        });
        state.refresh();
    }

    /** Moi API hop deu co scan nay roi thi bo di, con khong thi them vao nhung API hop. */
    public void tick(List<ApiEntry> on, ScanKind k) {
        List<ApiEntry> fit = on.stream().filter(a -> state.whyNot(a, k).isEmpty()).toList();
        List<ApiEntry> have = on.stream().filter(a -> a.job(k) != null).toList();
        if (have.isEmpty() && fit.isEmpty()) return;
        if (have.containsAll(fit)) change("Take " + k.label + " off", have, () -> plan.untick(have, k));
        else change("Add " + k.label + " to", fit, () -> plan.tick(fit, k));
    }

    public void move(ApiEntry a, ScanKind k, int by) { change("Move " + k.label + " on", List.of(a), () -> plan.move(a, k, by)); }

    /** Tang cai dat rieng cua cac API nay tren mot scan. */
    public Level level(List<ApiEntry> on, ScanKind k) {
        return Level.of(state.settings, on, k, key -> {
            SetupBefore was = SetupBefore.of(state.engine, on);
            state.undo.setup("Change " + SettingsCatalog.get(key).label() + " on " + ApiActions.name(on), () -> {
                was.undo(state.engine);
                state.refresh();
            });
        });
    }

    /** Tra moi cai dat cua scan nay ve mac dinh. */
    public void defaults(List<ApiEntry> on, ScanKind k) {
        change("Use all defaults of " + k.label + " on", on, () -> {
            for (ApiEntry a : on) for (String key : List.copyOf(a.own().all().getOrDefault(k, java.util.Map.of()).keySet())) a.own().remove(k, key);
            state.settings.ownChanged();
        });
    }

    /** Doi ten them va ten bo qua cua mot scan tren API nay, hoan tac mot lan la ve ca hai. */
    void names(ApiEntry a, ScanKind k, String what, Collection<String> add, Collection<String> skip) {
        change(what + " on", List.of(a), () -> {
            state.settings.set(List.of(a), k, OwnNames.ADD, OwnNames.text(add));
            state.settings.set(List.of(a), k, OwnNames.SKIP, OwnNames.text(skip));
        });
    }

    public void copy(ApiEntry from, List<ApiEntry> to) { change("Copy setup to", to, () -> plan.copy(from, to, (a, k) -> state.whyNot(a, k).isEmpty())); }

    /** API nay co gi de chep, va co cho nao de chep toi khong. */
    public boolean canCopy(List<ApiEntry> on) { return on.size() == 1 && state.engine.apis().size() > 1 && ScanPlan.hasSetup(on.get(0)); }

    /* ---- chay ---- */

    /** Tu day da gui request, nen cac buoc chuan bi truoc do khong hoan tac nua. */
    public void start(List<ApiEntry> on) {
        state.undo.started();
        plan.start(on);
        state.refresh();
    }

    public void retry(List<ApiEntry> on) {
        state.undo.started();
        plan.retry(on);
        state.refresh();
    }

    /** Chay not moi scan chua xong: loi, bi dung giua chung, hoac chua chay. */
    public void finish(List<ApiEntry> on) {
        state.undo.started();
        wake(on);
        plan.retry(on);
        plan.start(on);
        state.refresh();
    }

    /** Chay lai tu dau moi scan cua cac API nay. */
    public void again(List<ApiEntry> on) {
        state.undo.started();
        wake(on);
        state.engine.restart(on);
        state.refresh();
    }

    /** Scan bi loi dung luc API dang tam dung thi API van con tam dung, bam chay lai phai chay that. API cho dong y thi khong dung toi. */
    private void wake(List<ApiEntry> on) { on.stream().filter(a -> a.paused() && !a.active() && a.holdReason().isEmpty()).forEach(a -> state.engine.pause(a, false)); }

    /** Chay lai ngay mot scan da xong. */
    public void again(ApiEntry a, ScanKind k) {
        state.undo.started();
        state.engine.restart(a, k);
        state.refresh();
    }

    public void pause(List<ApiEntry> on) {
        on.stream().filter(Setup::live).forEach(a -> state.engine.pause(a, true));
        state.refresh();
    }

    /** DELETE gui di roi thi khong lay lai duoc, nen nhieu API cung luc thi hoi mot lan. */
    public boolean maySendDeletes(List<ApiEntry> on) {
        long risky = on.stream().filter(a -> ApiActions.held(a) && a.req().method().equals("DELETE")).count();
        return risky < 2 || ask.ok("The scans will send many DELETE requests to " + Text.plural(risky, "API") + ".\nThis can remove real data. Scan them anyway?");
    }

    /** Chay tiep. */
    public void resume(List<ApiEntry> on) {
        if (!maySendDeletes(on)) return;
        on.stream().filter(a -> a.active() && a.paused()).forEach(a -> state.engine.pause(a, false));
        state.refresh();
    }

    public void stop(List<ApiEntry> on) {
        on.stream().filter(ApiEntry::active).forEach(state.engine::stop);
        state.refresh();
    }

    /** Dang chay hoac dang cho, khong ke API phai doi nguoi dung dong y. */
    public static boolean live(ApiEntry a) { return a.active() && !ApiActions.held(a); }

    static List<ApiEntry> only(List<ApiEntry> from, Predicate<ApiEntry> which) { return from.stream().filter(which).toList(); }
}
