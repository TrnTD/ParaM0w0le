package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.OwnNames;
import com.trntd.param0w0le.scan.guess.WordList;
import com.trntd.param0w0le.scan.guess.WordList.Word;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.RowMenu;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.UndoButton;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Cac ten mot scan se thu tren mot API: xem, tim, them va bo bot. Chi doi cho scan nay cua API nay. */
final class WordsPanel extends JPanel {

    private enum Want { ALL, YOURS, SKIPPED }

    private final UiState state;
    private final Setup act;
    private final ApiEntry api;
    private final ScanKind kind;
    private final Options options;
    final SearchField search = new SearchField("Search names", 16, this::filter);
    private final Picker<Want> want = new Picker<>(this::filter);
    final SearchField box = new SearchField("Names to add", 22, null);
    private final FlatButton add = new FlatButton("Add", this::add);
    private final FlatButton skip = new FlatButton("Skip", this::flip);
    private final UndoButton undo;
    private final WrapText note = new WrapText("");
    private final WrapText said = new WrapText("", Look.font(), Palette.now().warn());
    final WordsTable table = new WordsTable();
    private WordList list;
    private String key = "";
    private int turn;

    WordsPanel(UiState state, Setup act, ApiEntry api, ScanKind kind) {
        super(new BorderLayout());
        this.state = state;
        this.act = act;
        this.api = api;
        this.kind = kind;
        options = state.settings.forApi(api, kind);
        undo = new UndoButton(state.undo);
        setBackground(Palette.now().bg());
        setBorder(Look.pad(10, 14, 12, 14));
        want.item("All names", Want.ALL).item("Added by you", Want.YOURS).item("Skipped", Want.SKIPPED);
        box.addActionListener(e -> add());
        box.setToolTipText("Put a space or a comma between names");
        Stack top = new Stack();
        top.setBorder(Look.pad(0, 0, 8, 0));
        top.put(new ButtonRow(search, want, skip, undo, box, add), 0);
        top.put(note, 8);
        top.put(said, 2);
        add(top, BorderLayout.NORTH);
        add(Look.scroll(table, Palette.now().bg()));
        table.getSelectionModel().addListSelectionListener(e -> buttons());
        new RowMenu(table).item(this::skipText, "DELETE", this::any, this::flip)
                .item(() -> table.getSelectedRowCount() < 2 ? "Copy name" : "Copy names", "control C", this::any, this::copy)
                .item("Select all", "control A", () -> !table.rows().isEmpty(), table::selectAll);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control Z"), "undo");
        getActionMap().put("undo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { state.undo.undo(); }
        });
        said.setVisible(false);
        refresh();
    }

    private boolean any() { return table.getSelectedRowCount() > 0; }

    private boolean allSkipped() { return any() && table.picked().stream().allMatch(Word::skipped); }

    private String skipText() { return allSkipped() ? "Put back" : "Skip"; }

    private void buttons() {
        skip.text(skipText());
        skip.setEnabled(any());
        undo.refresh();
    }

    /** Goi o moi nhip cap nhat, chi doc lai danh sach khi cai dat hoac response goc doi. */
    void refresh() {
        undo.refresh();
        StringBuilder k = new StringBuilder().append(System.identityHashCode(api.base())).append('|').append(state.engine.memory().learned().size());
        for (SettingGroup g : SettingsCatalog.groups()) for (Setting s : g.settings()) if (g.usedBy(s, kind)) k.append('|').append(options.value(s.key()));
        if (key.contentEquals(k)) return;
        key = k.toString();
        int mine = ++turn;
        // danh sach lon hoac file cua nguoi dung thi doc o luong khac, khong de giao dien khung
        if (!options.on("use bonus wordlist") && !options.on("use assetnote params") && !options.on("use custom wordlist")) {
            show(read());
            return;
        }
        if (list == null) note.text("Reading the wordlists...");
        Thread.ofVirtual().start(() -> {
            WordList next = read();
            SwingUtilities.invokeLater(() -> { if (mine == turn) show(next); });
        });
    }

    private WordList read() { return new WordList(api, kind, options, state.engine.memory()); }

    private void show(WordList next) {
        list = next;
        long skipped = next.words().stream().filter(Word::skipped).count();
        long yours = next.words().stream().filter(w -> w.yours() && !w.skipped()).count();
        note.text(Text.plural(next.words().size() - skipped, "name") + " to try" + (yours > 0 ? ", " + yours + " added by you" : "") + (skipped > 0 ? ", " + skipped + " skipped" : "") + ". "
                + (next.problem().isEmpty() ? "" : next.problem() + ". ")
                + (api.resp().ok() ? "" : "Names from the response join when the scan starts. ")
                + "A change counts from the next time this scan runs on this API.");
        filter();
    }

    private void filter() {
        if (list == null) return;
        String q = search.query();
        table.show(list.words().stream().filter(w -> want.value() == Want.ALL || (want.value() == Want.SKIPPED ? w.skipped() : w.yours()))
                .filter(w -> w.name().toLowerCase().contains(q)).toList());
        buttons();
    }

    private void say(String text) {
        said.text(text);
        said.setVisible(!text.isEmpty());
    }

    private Set<String> folded(List<Word> which) { return which.stream().map(w -> list.fold(w.name())).collect(Collectors.toSet()); }

    /** Cac ten bo qua, tru nhung ten nay. */
    private Set<String> without(List<Word> back) {
        Set<String> gone = folded(back);
        Set<String> skip = OwnNames.skipped(options);
        // bo X-Foo thi X_Foo cung bi bo theo, nen dua lai kieu nao cung phai go ca hai
        skip.removeIf(s -> gone.contains(list.fold(s)) || kind == ScanKind.HEADER && gone.contains(list.fold(s).replace('-', '_')));
        return skip;
    }

    /** Them ten dang bi bo qua thi la dua no tro lai. */
    void add() {
        if (list == null) return;
        List<String> typed = list.clean(Arrays.stream(box.getText().split("[\\s,]+")).filter(s -> !s.isBlank()).toList());
        if (typed.isEmpty()) return;
        List<String> fresh = new ArrayList<>();
        List<Word> back = new ArrayList<>();
        List<String> have = new ArrayList<>();
        List<String> known = new ArrayList<>();
        for (String n : typed) {
            Word w = list.find(n);
            if (w != null) {
                if (w.skipped()) back.add(w); else have.add(n);
            } else if (list.known(n)) known.add(n); else fresh.add(n);
        }
        if (!fresh.isEmpty() || !back.isEmpty()) {
            Set<String> add = OwnNames.added(options);
            add.addAll(fresh);
            // ten chi nam trong danh sach bo qua thi khong noi nao dua no ra thu, phai ghi vao phan them
            back.stream().filter(w -> w.from().isEmpty()).forEach(w -> add.add(w.name()));
            Set<String> skip = without(back);
            act.names(api, kind, "Add " + (typed.size() == 1 ? typed.get(0) : typed.size() + " names"), add, skip);
        }
        box.setText("");
        say((have.isEmpty() ? "" : some(have) + " already in the list. ")
                + (known.isEmpty() ? "" : some(known) + " never tried, already in the request or too well known."));
        refresh();
    }

    private static String some(List<String> names) { return names.size() == 1 ? names.get(0) + " is" : names.size() + " names are"; }

    /** Bo cac ten dang chon, hoac dua lai neu tat ca deu dang bi bo. Ten tu them thi bo han. */
    void flip() {
        List<Word> on = table.picked();
        if (on.isEmpty()) return;
        boolean back = allSkipped();
        Set<String> add = OwnNames.added(options);
        Set<String> skip = back ? without(on) : OwnNames.skipped(options);
        if (!back) {
            Set<String> gone = folded(on);
            add.removeIf(a -> gone.contains(list.fold(a)));
            on.stream().filter(w -> !w.skipped() && !w.onlyYours()).forEach(w -> skip.add(w.name()));
        }
        act.names(api, kind, (back ? "Put back " : "Skip ") + (on.size() == 1 ? on.get(0).name() : on.size() + " names"), add, skip);
        say("");
        refresh();
    }

    private void copy() {
        String text = table.picked().stream().map(Word::name).collect(Collectors.joining("\n"));
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
    }
}
