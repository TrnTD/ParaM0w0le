package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.Shown;
import com.trntd.param0w0le.util.Text;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import java.util.function.BooleanSupplier;

/** Menu chuot phai va phim tat cua bang Logger. */
final class LoggerMenu {

    private final UiState state;
    private final LoggerTable table;
    private final LoggerFilters filters;
    private final LoggerEdits edits;
    private final LoggerSends sends;
    private final BulkBar bulk;

    LoggerMenu(UiState state, LoggerTable table, LoggerFilters filters, LoggerEdits edits, LoggerSends sends, BulkBar bulk) {
        this.state = state;
        this.table = table;
        this.filters = filters;
        this.edits = edits;
        this.sends = sends;
        this.bulk = bulk;
    }

    /** searching: dang tim do thi chua biet dong nao bi giau. */
    void attach(LoggerColumns columns, LoggerMemory memory, BooleanSupplier searching) {
        new RowMenu(table)
                .item("Send to Repeater", "control R", this::free, sends::toRepeater)
                .item("Send to Intruder", "control I", this::free, sends::toIntruder)
                .item("Send to Organizer", null, this::free, sends::toOrganizer)
                .separator()
                .highlight(this::any, edits::mark)
                .item(() -> edits.noted() ? "Edit note" : "Add note", "control M", this::any, edits::note)
                .item("Delete note", null, edits::noted, edits::deleteNotes)
                .separator()
                .item("Open API", "ENTER", () -> api() != null, this::openApi)
                .submenu("Show only", this::any, this::fillOnly)
                .submenu("Columns", () -> true, columns::fill)
                .separator()
                .item(() -> many() ? "Copy URLs" : "Copy URL", null, this::free, sends::copyUrls)
                .item("Copy as curl (bash)", null, this::free, sends::copyCurl)
                .item(() -> many() ? "Copy rows" : "Copy row", "control C", this::free, sends::copyRows)
                .submenu("Export selected", this::free, m -> fillExport(m, true))
                .separator()
                .item(() -> "Delete" + (any() ? " " + Text.plural(table.getSelectedRowCount(), "request") : ""), "DELETE", this::any, edits::delete)
                .submenu("Delete more", () -> !searching.getAsBoolean() && table.getRowCount() + edits.hiddenCount() > 0, this::fillDelete)
                .item(() -> memory.undo.isEmpty() ? "Undo delete" : "Undo delete of " + Text.plural(memory.undo.next(), "request"),
                        "control Z", () -> !memory.undo.isEmpty(), edits::undo);
    }

    private boolean any() { return table.getSelectedRowCount() > 0; }

    private boolean many() { return table.getSelectedRowCount() > 1; }

    /** Co dong dang chon va khong co viec nao dang chay do. */
    private boolean free() { return any() && !bulk.busy(); }

    private ApiEntry api() {
        LoggedRequest r = table.picked();
        return r == null ? null : state.engine.api(r.apiId());
    }

    private void openApi() {
        state.select(api());
        state.go(UiState.View.APIS);
    }

    private static void add(JMenu m, String text, boolean enabled, Runnable action) {
        JMenuItem i = new JMenuItem();
        i.putClientProperty("html.disable", Boolean.TRUE);
        i.setText(text);
        i.setEnabled(enabled);
        i.addActionListener(e -> action.run());
        m.add(i);
    }

    void fillOnly(JMenu m) {
        LoggedRequest r = table.picked();
        if (r == null) return;
        add(m, (filters.listed(r) ? "This API: " : "Deleted API, search for its name: ") + Text.cut(Shown.text(r.api()), 60), true, () -> filters.only(r));
        add(m, "This scan: " + r.kind().label, true, () -> filters.only(r.kind()));
        add(m, "This host: " + Text.cut(Shown.text(r.host()), 60), true, () -> filters.pinHost(r.host()));
    }

    void fillDelete(JMenu m) {
        int hidden = edits.hiddenCount();
        add(m, String.format("Everything except the selected rows (%,d)", edits.otherCount()), any() && edits.otherCount() > 0, edits::deleteOthers);
        add(m, String.format("All rows shown (%,d)", table.getRowCount()), table.getRowCount() > 0, edits::deleteShown);
        add(m, String.format("All rows hidden by the filters (%,d)", hidden), hidden > 0, edits::deleteHidden);
    }

    void fillExport(JMenu m, boolean selected) {
        add(m, "Table as CSV", true, () -> sends.export(ExportJob.Format.CSV, selected ? table.pickedAll() : table.shown()));
        add(m, "Full messages as XML, like Burp's Save items", true, () -> sends.export(ExportJob.Format.XML, selected ? table.pickedAll() : table.shown()));
    }
}
