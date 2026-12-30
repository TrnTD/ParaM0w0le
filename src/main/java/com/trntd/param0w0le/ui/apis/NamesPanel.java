package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.SaveFile;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Moi ten se duoc thu tren mot API. Moi API xep theo cung mot thu tu, ten tim thay len dau. */
final class NamesPanel extends JPanel {

    /** Dai hon muc nay thi loc va sap xep o luong khac, khong thi go chu bi khung. */
    private static final int LONG = 4_000;
    private static final int MANY = 20;

    private final UiState state;
    private final Retests retests;
    private final SearchField search = new SearchField("Was a name tested? Search it", 20, this::rebuild);
    private final Picker<ScanKind> type = new Picker<>(this::rebuild);
    private final Picker<NameRow.Want> want = new Picker<>(this::rebuild);
    private final FlatButton export = new FlatButton("Export CSV", this::export);
    private final WrapText note = new WrapText("");
    private final NamesTable table;
    private ApiEntry api;
    private Map<String, Finding> found = Map.of();
    private String key = "";
    private int turn;

    NamesPanel(UiState state, Retests retests) {
        super(new BorderLayout());
        this.state = state;
        this.retests = retests;
        setOpaque(false);
        type.item("Any input type", null);
        for (ScanKind k : ScanKind.values()) if (k.guesses()) type.item(k.label, k);
        want.item("Any result", NameRow.Want.ANY).item("Found", NameRow.Want.FOUND).item("No effect", NameRow.Want.NO_EFFECT).item("Not tested", NameRow.Want.NOT_TESTED);
        table = new NamesTable(this::result);
        menu(new RowMenu(table));
        Stack top = new Stack();
        top.setBorder(Look.pad(4, 0, 8, 0));
        top.put(new ButtonRow(search, type, want, export), 0);
        top.put(note, 8);
        add(top, BorderLayout.NORTH);
        add(Look.scroll(table, Palette.now().bg()));
    }

    private boolean any() { return table.getSelectedRowCount() > 0; }

    private void menu(RowMenu m) {
        m.item(() -> table.getSelectedRowCount() < 2 ? "Test again" : "Test " + table.getSelectedRowCount() + " names again", null,
                () -> any() && table.getSelectedRowCount() <= MANY, this::again);
        m.item("Show this find", "ENTER", () -> table.getSelectedRowCount() == 1 && find(table.picked().get(0)) != null, () -> state.select(find(table.picked().get(0))));
        m.separator();
        m.item(() -> table.getSelectedRowCount() < 2 ? "Copy name" : "Copy names", "control C", this::any, this::copy);
        m.item("Select all", "control A", () -> !table.rows().isEmpty(), table::selectAll);
        m.item("Export CSV...", null, () -> !table.rows().isEmpty(), this::export);
    }

    private Finding find(NameRow n) { return found.get(NameRow.key(n.kind(), n.text())); }

    private void copy() {
        List<NameRow> on = table.picked();
        Clip.put(on.stream().map(n -> Marker.nameOf(n.text())).distinct().collect(Collectors.joining("\n")));
        Toast.show(this, on.size() == 1 ? "Name copied" : Text.plural(on.size(), "name") + " copied");
    }

    private void again() {
        Map<ScanKind, List<String>> by = new HashMap<>();
        for (NameRow n : table.picked()) by.computeIfAbsent(n.kind(), k -> new ArrayList<>()).add(n.text());
        by.forEach((k, names) -> retests.start(api, k, names));
        Toast.show(this, state.engine.paused() || api.paused() ? "Queued. It starts when you press Resume" : "Testing again");
        state.refresh();
    }

    private void export() {
        List<NameRow> rows = List.copyOf(table.rows());
        String text = NamesCsv.text(api.label(), rows, n -> result(n).text());
        if (SaveFile.ask(this, "Export names", "param0w0le-names.csv", to -> Files.writeString(to, text))) Toast.show(this, "Exported " + Text.plural(rows.size(), "name"));
    }

    private List<ScanJob> jobs() {
        return api.kinds().stream().filter(ScanKind::guesses).map(api::job).filter(Objects::nonNull).toList();
    }

    void refresh(ApiEntry a) {
        api = a;
        StringBuilder k = new StringBuilder().append(a.id());
        for (ScanJob j : jobs()) {
            k.append('|').append(System.identityHashCode(j)).append(':').append(j.nameCount());
            // chi khi loc theo ket qua thi tien do moi lam doi danh sach
            if (want.value() != NameRow.Want.ANY && want.value() != NameRow.Want.FOUND) k.append(':').append(j.tested()).append(j.state());
        }
        for (Finding f : state.engine.findings().of(a.id())) k.append(',').append(f.id());
        if (!key.contentEquals(k)) {
            key = k.toString();
            rebuild();
        } else {
            table.repaint();
        }
    }

    private void rebuild() {
        if (api == null) return;
        Map<String, Finding> finds = new HashMap<>();
        for (Finding f : state.engine.findings().of(api.id())) for (String n : f.names()) finds.putIfAbsent(f.kind().id + "|" + n, f);
        found = finds;
        List<ScanJob> jobs = jobs();
        NameRow.Query q = new NameRow.Query(search.query(), type.value(), want.value());
        int mine = ++turn;
        if (jobs.stream().mapToInt(ScanJob::nameCount).sum() < LONG) {
            show(NameRow.read(jobs, finds, q), jobs);
            return;
        }
        Thread.ofVirtual().start(() -> {
            List<NameRow> rows = NameRow.read(jobs, finds, q);
            SwingUtilities.invokeLater(() -> { if (mine == turn) show(rows, jobs); });
        });
    }

    private void show(List<NameRow> rows, List<ScanJob> jobs) {
        table.show(rows);
        export.setEnabled(!rows.isEmpty());
        boolean none = jobs.stream().allMatch(j -> j.nameCount() == 0);
        boolean filtered = type.value() != null || want.value() != NameRow.Want.ANY;
        note.text(jobs.isEmpty() ? "No guessing scan is on for this API. Tick one in Set up scans." : none ? jobs.stream().allMatch(j -> j.state().over())
                ? "The names of this scan weren't kept. Scan it again to see them." : "The list appears when the scan starts."
                : rows.isEmpty() ? filtered ? "No name matches. Clear the search or pick Any input type and Any result."
                : "This name isn't in the lists used here. Turn on a larger wordlist to include it."
                : Text.plural(rows.size(), "name") + ". Names found in this API's own response are added to your wordlists.");
    }

    private NamesTable.Shown result(NameRow n) {
        Retests.Result r = retests.result(api, n.kind(), n.text());
        if (r == Retests.Result.WAITING) return new NamesTable.Shown("Testing again", true);
        if (n.found() && find(n) != null && find(n).noAnswer()) return new NamesTable.Shown("No answer", true);
        if (n.job().isLate(n.text()) && !n.job().state().over()) return new NamesTable.Shown("No answer, trying again at the end", false);
        if (n.found()) return new NamesTable.Shown(r == Retests.Result.NO ? "Found, but not when tested again" : "Found", true);
        if (r == Retests.Result.NO) return new NamesTable.Shown("No effect, tested again", false);
        return new NamesTable.Shown(n.tested() ? "No effect" : n.job().state().over() ? "Not tested" : "Not tested yet", false);
    }
}
