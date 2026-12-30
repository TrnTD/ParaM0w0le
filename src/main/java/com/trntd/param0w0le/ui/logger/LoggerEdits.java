package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.log.RequestLog;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.NoteDialog;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

/** Xoa, hoan tac, to mau va ghi chu. */
final class LoggerEdits {

    /** Viec cua LoggerView sau moi thay doi. */
    interface Host {

        /** Doc lai phan vua doi. */
        void rowsChanged();

        /** Mau hoac ghi chu vua doi. */
        void tagsChanged();

        /** Dong dang mo o khung duoi vua bi xoa. */
        void closed();

        LoggedRequest open();
    }

    private final UiState state;
    private final RequestLog log;
    private final LoggerTable table;
    private final LoggerModel model;
    private final LoggerMemory memory;
    private final Host host;
    /** Nhan (dang ghi chu cho cai gi, ghi chu hien co). Tach ra de test khong phai bam hop thoai. */
    BinaryOperator<String> askNote;

    LoggerEdits(UiState state, LoggerTable table, LoggerModel model, LoggerMemory memory, Host host) {
        this.state = state;
        this.log = state.engine.requests();
        this.table = table;
        this.model = model;
        this.memory = memory;
        this.host = host;
        this.askNote = (what, now) -> NoteDialog.ask(table, what, now);
    }

    void delete() {
        int at = table.getSelectedRow();
        gone(log.remove(table.pickedAll()));
        // chon dong ke tiep de bam Delete lien tuc duoc
        int next = Math.min(at, table.getRowCount() - 1);
        if (next < 0) return;
        table.setRowSelectionInterval(next, next);
        table.scrollRectToVisible(table.getCellRect(next, 0, true));
    }

    void deleteOthers() { gone(log.remove(others())); }

    void deleteShown() { gone(log.remove(model.rows())); }

    void deleteHidden() { gone(log.remove(hidden())); }

    void clear() { gone(log.clear()); }

    int otherCount() { return Math.max(0, log.size() - table.getSelectedRowCount()); }

    int hiddenCount() { return memory.filter.active() ? Math.max(0, log.size() - model.getRowCount()) : 0; }

    private List<LoggedRequest> others() { return allBut(table.pickedAll()); }

    private List<LoggedRequest> hidden() { return allBut(model.rows()); }

    /** Request vua toi ma bang chua kip doc thi khong tinh, nguoi dung chua thay no. */
    private List<LoggedRequest> allBut(List<LoggedRequest> keep) {
        Set<Integer> ids = keep.stream().map(LoggedRequest::id).collect(Collectors.toCollection(HashSet::new));
        return log.since(0).added().stream().filter(r -> model.knows(r) && !ids.contains(r.id())).toList();
    }

    private void gone(List<LoggedRequest> rows) {
        if (rows.isEmpty()) return;
        memory.undo.push(rows, state.settings.number("log max requests"));
        LoggedRequest open = host.open();
        host.rowsChanged();
        if (open != null && rows.stream().anyMatch(r -> r.id() == open.id())) host.closed();
        table.requestFocusInWindow();
        Toast.undo(table, "Deleted " + Text.plural(rows.size(), "request"), this::undo);
    }

    void undo() {
        if (memory.undo.isEmpty()) return;
        List<LoggedRequest> rows = memory.undo.pop();
        int back = log.restore(rows);
        host.rowsChanged();
        table.pick(rows);
        Toast.show(table, "Restored " + Text.plural(back, "request")
                + (back == rows.size() ? "" : String.format(". %,d no longer fit, Logger is full", rows.size() - back)));
    }

    void mark(Mark m) {
        log.mark(table.pickedAll(), m);
        host.tagsChanged();
    }

    void note() {
        List<LoggedRequest> rows = table.pickedAll();
        List<String> now = rows.stream().map(r -> r.tag().note()).distinct().toList();
        String typed = askNote.apply(rows.size() == 1 ? "request " + rows.get(0).id() : Text.plural(rows.size(), "request"), now.size() == 1 ? now.get(0) : "");
        // cac dong dang co ghi chu khac nhau ma khong go gi thi khong xoa nham het
        if (typed == null || typed.isEmpty() && now.size() > 1) return;
        log.note(rows, typed);
        host.tagsChanged();
    }

    boolean noted() { return table.getSelectedRowCount() > 0 && table.pickedAll().stream().anyMatch(r -> !r.tag().note().isEmpty()); }

    void deleteNotes() {
        Map<LoggedRequest, String> old = new LinkedHashMap<>();
        for (LoggedRequest r : table.pickedAll()) if (!r.tag().note().isEmpty()) old.put(r, r.tag().note());
        log.note(old.keySet(), "");
        host.tagsChanged();
        Toast.undo(table, "Deleted " + Text.plural(old.size(), "note"), () -> {
            old.forEach((r, text) -> log.note(List.of(r), text));
            host.tagsChanged();
        });
    }
}
