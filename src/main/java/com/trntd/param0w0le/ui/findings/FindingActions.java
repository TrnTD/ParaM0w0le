package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.NoteDialog;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.ui.kit.Undos;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Nhung viec lam thay doi ket qua: xoa, danh dau, ghi chu, kiem tra lai. Bang va cot chi tiet dung chung. */
public final class FindingActions {

    private final UiState state;
    private final JComponent near;
    private final Undos undo;

    /** undo: noi giu cac buoc de hoan tac, moi tab mot noi. */
    public FindingActions(UiState state, JComponent near, Undos undo) {
        this.undo = undo;
        this.state = state;
        this.near = near;
    }

    private static String name(List<Finding> l) { return l.size() == 1 ? l.get(0).name() : Text.plural(l.size(), "find"); }

    void delete(List<Finding> which) {
        if (which.isEmpty()) return;
        List<Finding> gone = List.copyOf(which);
        Finding open = state.finding();
        state.engine.findings().remove(new HashSet<>(gone));
        Runnable back = undo.push("Delete " + name(gone), () -> {
            state.engine.findings().restore(gone);
            state.select(gone.contains(open) ? open : gone.get(0));
        });
        state.refresh();
        Toast.undo(near, "Deleted " + name(gone), back);
    }

    List<Finding> wrongOnes() { return state.engine.findings().all().stream().filter(Finding::falsePositive).toList(); }

    public void falsePositive(List<Finding> which, boolean wrong) {
        Map<Finding, Boolean> before = new HashMap<>();
        for (Finding f : which) if (f.falsePositive() != wrong) before.put(f, !wrong);
        if (before.isEmpty()) return;
        before.keySet().forEach(f -> f.falsePositive(wrong));
        undo.push(wrong ? "Mark as false positive" : "Restore", () -> {
            before.forEach(Finding::falsePositive);
            state.refresh();
        });
        state.refresh();
    }

    void highlight(List<Finding> which, Mark mark) {
        Map<Finding, Mark> was = new HashMap<>();
        for (Finding f : which) was.put(f, f.tag().mark());
        which.forEach(f -> f.tag().mark(mark));
        undo.push("Highlight " + name(which), () -> {
            was.forEach((f, m) -> f.tag().mark(m));
            state.refresh();
        });
        state.refresh();
    }

    void note(List<Finding> which) {
        if (which.isEmpty()) return;
        Finding f = which.get(0);
        boolean oneInput = which.stream().allMatch(x -> x.groupKey().equals(f.groupKey()));
        String what = which.size() == 1 ? f.name() : oneInput ? f.name() + " on " + Text.plural(which.size(), "API") : Text.plural(which.size(), "find");
        String now = InputGroup.noteOf(which);
        String next = NoteDialog.ask(near, what, now);
        if (next == null || next.equals(now)) return;
        Map<Finding, String> was = new HashMap<>();
        for (Finding x : which) was.put(x, x.tag().note());
        which.forEach(x -> x.tag().note(next));
        undo.push("Note on " + what, () -> {
            was.forEach((x, n) -> x.tag().note(n));
            state.refresh();
        });
        state.refresh();
    }

    void recheck(List<Finding> which) {
        Rechecks.start(state.engine, which);
        Rechecks.keepGoing(near);
        state.refresh();
    }

    boolean canUndo() { return !undo.isEmpty(); }

    void undo() { undo.undo(); }
}
