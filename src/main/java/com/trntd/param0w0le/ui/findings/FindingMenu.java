package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.util.Text;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JTable;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Menu chuot phai va phim tat cua bang ket qua. */
final class FindingMenu {

    private static final int MANY_APIS = 12;

    private FindingMenu() { }

    /** wrong: danh dau false positive roi chuyen sang dong ke tiep. */
    static void attach(FindingTable table, FindingActions act, FindingSender send, FilterBar filters, Consumer<Boolean> wrong) {
        Supplier<List<Finding>> on = table::pickedFinds;
        BooleanSupplier any = () -> table.getSelectedRow() >= 0;
        BooleanSupplier linked = () -> any.getAsBoolean() && send.hasApi(table.lead().first());
        new RowMenu((JTable) table)
                .item("Open the API", "ENTER", linked, () -> send.openApi(table.lead().first()))
                .item("Show requests in Logger", null, linked, () -> send.showRequests(table.lead().first()))
                .submenu("Show only", any, m -> fillOnly(m, table.lead(), filters))
                .separator()
                .item(() -> to("Repeater", on.get()), "control R", any, () -> send.toRepeater(on.get()))
                .item(() -> to("Intruder", on.get()), "control I", any, () -> send.toIntruder(on.get()))
                .item(() -> to("Organizer", on.get()), null, any, () -> send.toOrganizer(on.get()))
                .item(() -> many("Check again", "Check %s again", on.get()), null, any, () -> act.recheck(on.get()))
                .separator()
                .highlight(any, m -> act.highlight(on.get(), m))
                .item(() -> InputGroup.noteOf(on.get()).isEmpty() ? "Add note" : "Edit note", "control M", any, () -> act.note(on.get()))
                .item(() -> allWrong(on.get()) ? "Restore" : many("Mark as false positive", "Mark %s as false positive", on.get()), null, any,
                        () -> wrong.accept(!allWrong(on.get())))
                .separator()
                .item(() -> table.getSelectedRowCount() > 1 || on.get().stream().anyMatch(f -> f.names().size() > 1) ? "Copy names" : "Copy name", "control C", any, () -> send.copyNames(on.get()))
                .item(() -> on.get().size() > 1 ? "Copy URLs" : "Copy URL", null, any, () -> send.copyUrls(on.get()))
                .item("Copy as report", null, any, () -> send.copyReport(on.get()))
                .submenu("Export selected", any, m -> send.exports(on).forEach(m::add))
                .separator()
                .item(() -> many("Delete", "Delete %s", on.get()), "DELETE", any, () -> act.delete(on.get()))
                .item(() -> act.wrongOnes().isEmpty() ? "Delete all false positives" : "Delete all " + Text.plural(act.wrongOnes().size(), "false positive"), null,
                        () -> !act.wrongOnes().isEmpty(), () -> act.delete(act.wrongOnes()))
                .item("Undo", "control Z", act::canUndo, act::undo)
                .item("Select all", "control A", () -> table.getRowCount() > 0, table::selectAll);
    }

    /** Bat bo loc tuong ung. Dong gop nhieu API thi liet ke tung API de chon. */
    static void fillOnly(JMenu m, InputGroup g, FilterBar filters) {
        if (g == null) return;
        Finding f = g.first();
        for (Finding x : g.all().subList(0, Math.min(MANY_APIS, g.size()))) {
            m.add(MenuButton.item((g.size() == 1 ? "This API: " : "API: ") + Text.cut(x.api(), 60), () -> filters.onlyApi(x.apiId())));
        }
        if (g.size() > MANY_APIS) {
            JMenuItem more = MenuButton.item(Text.plural(g.size() - MANY_APIS, "more API") + ", use the API filter above the table", () -> { });
            more.setEnabled(false);
            m.add(more);
        }
        m.addSeparator();
        m.add(MenuButton.item("This scan: " + f.kind().label, () -> filters.only(f.kind())));
        m.add(MenuButton.item("This severity: " + f.severity().label, () -> filters.only(f.severity())));
    }

    static boolean allWrong(List<Finding> which) { return !which.isEmpty() && which.stream().allMatch(Finding::falsePositive); }

    private static String to(String where, List<Finding> which) { return many("Send to " + where, "Send %s to " + where, which).replace("find", "request"); }

    /** Mot dong co the la nhieu ket qua, nen luon noi ro so luong. */
    static String many(String one, String more, List<Finding> which) { return which.size() < 2 ? one : more.formatted(Text.plural(which.size(), "find")); }
}
