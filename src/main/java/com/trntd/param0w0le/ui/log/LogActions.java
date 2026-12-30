package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.SaveFile;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JTable;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Nhung viec lam duoc voi cac dong log: mo, chep, luu, xoa va hoan tac. Dung chung cho bang lan scan va bang cac buoc. */
final class LogActions {

    /**
     * Mot bang co chua dong log. one: dong de mo, null neu khong chon dung mot dong. shown: cac dong dang chon ma bo loc cho thay.
     * all: ca nhung dong bi bo loc an, vi xoa mot lan scan la xoa het no.
     */
    record Source(JTable table, Supplier<LogEntry> one, Supplier<List<LogEntry>> shown, Supplier<List<LogEntry>> all) { }

    private final UiState state;
    private final EventLog log;
    private final LogMemory memory;
    private final Runnable changed;
    /** Tach ra de test khong dung toi clipboard that. */
    Consumer<String> clipboard = s -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(s), null);

    LogActions(UiState state, LogMemory memory, Runnable changed) {
        this.state = state;
        this.log = state.engine.log();
        this.memory = memory;
        this.changed = changed;
    }

    void menu(Source s, Consumer<RowMenu> first) {
        RowMenu m = new RowMenu(s.table);
        first.accept(m);
        m.item(() -> finding(s.one.get()) != null ? "Open find" : "Open API", "ENTER", () -> opens(s.one.get()), () -> open(s.one.get()))
                .item("Show its requests in Logger", null, () -> api(s.one.get()) != null, () -> state.showRequests(api(s.one.get())))
                .separator()
                .item(() -> "Copy" + count(s.shown), "control C", () -> !s.shown.get().isEmpty(), () -> copy(s.table, s.shown.get()))
                .item(() -> "Save" + count(s.shown) + " to a file", null, () -> !s.shown.get().isEmpty(), () -> save(s.table, s.shown.get()))
                .separator()
                .item(() -> "Delete" + count(s.all), "DELETE", () -> s.table.getSelectedRowCount() > 0, () -> delete(s))
                .item(this::undoText, "control Z", this::canUndo, this::undo);
    }

    private static String count(Supplier<List<LogEntry>> lines) {
        int n = lines.get().size();
        return n == 0 ? "" : " " + Text.plural(n, "line");
    }

    Finding finding(LogEntry e) { return e == null || e.findingId() == 0 ? null : state.engine.findings().byId(e.findingId()); }

    private ApiEntry api(LogEntry e) { return e == null || e.apiId() == 0 ? null : state.engine.api(e.apiId()); }

    private boolean opens(LogEntry e) { return finding(e) != null || api(e) != null; }

    /** Mo ket qua ma dong nay bao, khong co thi mo API cua no. */
    void open(LogEntry e) {
        Finding f = finding(e);
        if (f != null) {
            if (state.view() != UiState.View.FINDINGS) state.go(UiState.View.APIS);
            state.select(f);
        } else if (e != null) {
            open(e.apiId());
        }
    }

    void open(int apiId) {
        ApiEntry a = apiId == 0 ? null : state.engine.api(apiId);
        if (a == null) return;
        state.select(a);
        state.go(UiState.View.APIS);
    }

    void copy(JTable from, List<LogEntry> lines) {
        if (lines.isEmpty()) return;
        clipboard.accept(LogText.of(lines));
        Toast.show(from, "Copied " + Text.plural(lines.size(), "line"));
    }

    void save(JTable from, List<LogEntry> lines) {
        if (lines.isEmpty()) return;
        if (SaveFile.ask(from, "Save log", "param0w0le-log.txt", f -> Files.writeString(f, LogText.of(lines) + "\n"))) {
            Toast.show(from, "Saved " + Text.plural(lines.size(), "line"));
        }
    }

    private void delete(Source s) {
        int at = s.table.getSelectedRow();
        gone(s.table, log.remove((Collection<LogEntry>) s.all.get()));
        // chon dong ke tiep de bam Delete lien tuc duoc
        int next = Math.min(at, s.table.getRowCount() - 1);
        if (next >= 0) s.table.setRowSelectionInterval(next, next);
    }

    void clear(JTable from) { gone(from, log.clear()); }

    private void gone(JTable from, List<LogEntry> lines) {
        if (lines.isEmpty()) return;
        memory.undo.push(lines, EventLog.MAX);
        changed.run();
        from.requestFocusInWindow();
        Toast.undo(from, "Deleted " + Text.plural(lines.size(), "line"), this::undo);
    }

    boolean canUndo() { return !memory.undo.isEmpty(); }

    String undoText() { return canUndo() ? "Undo delete of " + Text.plural(memory.undo.next(), "line") : "Undo delete"; }

    void undo() {
        if (!canUndo()) return;
        log.restore(memory.undo.pop());
        changed.run();
    }
}
