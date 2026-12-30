package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.settings.SettingsList;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Ben phai cua so Set up scans: cai dat cua mot scan, chi cho cac API dang lam. */
final class KindSettings extends JPanel {

    private final UiState state;
    private final Setup act;
    private final KindHead head = new KindHead();
    private final JLabel who = Look.heading("");
    final SearchField search = new SearchField("Search settings", 16, this::fill);
    private final FlatButton changed = new FlatButton("Changed only", null).small();
    private final FlatButton defaults = new FlatButton("Use all defaults", this::defaults).small();
    private final FlatButton again = new FlatButton("Scan again", this::again).small();
    private final FlatButton names = new FlatButton("See the names", this::names).small();
    private final WordsWindow words;
    private final SettingsList list;
    private String key = "";

    KindSettings(UiState state, Setup act) {
        super(new BorderLayout());
        this.state = state;
        this.act = act;
        words = new WordsWindow(state, act);
        list = new SettingsList(state.settings);
        search.small();
        changed.addActionListener(e -> {
            changed.on(!changed.on());
            fill();
        });
        setBackground(Palette.now().bg());
        Stack top = new Stack();
        top.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(10, 14, 8, 14)));
        top.put(head, 0);
        top.put(new ButtonRow(who, search, names, changed, defaults, again), 10);
        add(top, BorderLayout.NORTH);
        list.setBorder(Look.pad(8, 14, 16, 14));
        add(Look.scroll(list, Palette.now().bg()));
    }

    private void defaults() { act.defaults(state.chosen(), state.kind); }

    private void again() { act.again(state.chosen().get(0), state.kind); }

    private void names() { words.open(this, state.chosen().get(0), state.kind); }

    private void fill() {
        if (state.chosen().isEmpty()) return;
        list.fill(act.level(state.chosen(), state.kind), state.kind, search.query(), changed.on());
        list.toTop();
    }

    void toTop() { list.toTop(); }

    void refresh() {
        List<ApiEntry> on = state.chosen();
        ScanKind k = state.kind;
        String now = k + "|" + on.stream().map(ApiEntry::id).toList();
        Set<String> own = new HashSet<>();
        on.forEach(a -> own.addAll(a.own().all().getOrDefault(k, Map.of()).keySet()));
        if (own.isEmpty() && changed.on()) {
            changed.on(false);
            key = "";
        }
        if (!now.equals(key)) {
            key = now;
            head.show(k);
            fill();
        } else {
            list.refresh();
        }
        who.setText(on.size() == 1 ? "Settings for this API only" : "Settings for these " + on.size() + " APIs only");
        changed.setVisible(!own.isEmpty());
        changed.text("Changed only (" + own.size() + ")");
        defaults.setVisible(!own.isEmpty());
        // moi API mot danh sach, vi ten con lay tu response cua chinh no
        names.setVisible(k.guesses());
        names.setEnabled(on.size() == 1 && state.whyNot(on.get(0), k).isEmpty());
        names.setToolTipText(on.size() > 1 ? "Pick one API to see its names. To change all of these, use Also try these names and Skip these names below"
                : "See every name this scan tries, add some or skip some");
        words.refresh();
        ScanJob j = on.size() == 1 ? on.get(0).job(k) : null;
        again.setVisible(j != null && j.state().over());
    }
}
