package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.setup.KindHead;
import com.trntd.param0w0le.ui.setup.KindTicks;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.util.Arrays;

/** Tab Settings: gia tri mac dinh. Trai chon dung chung hay mot scan, phai la cac muc cua no. Gia tri rieng tung API nam o Set up scans. */
public final class SettingsView extends JPanel implements Refreshable {

    private final UiState state;
    private final SearchField search = new SearchField("Search every setting", 20, this::filter);
    private final FlatButton changed = new FlatButton("Changed only", null);
    private final MenuButton more = new MenuButton("More");
    private final SettingsList list;
    private final SavedWhere where;
    private final SharedRow shared = new SharedRow(() -> open(null));
    private final KindTicks ticks;
    private final KindHead head = new KindHead();
    private final FlatButton defaults = new FlatButton("Use all defaults", this::defaults).small();
    private final Stack about = new Stack();
    /** Null: cac gia tri dung chung. */
    private ScanKind kind;

    public SettingsView(UiState state) {
        super(new BorderLayout());
        this.state = state;
        this.list = new SettingsList(state.settings);
        SettingsTransfer files = new SettingsTransfer(state.settings, this, this::changedOutside);
        more.item("Export settings", files::exportFile).item("Import settings", files::importFile)
                .item(() -> "Reset all", () -> changes() > 0, Tone.RED, files::resetAll);
        where = new SavedWhere(state.settings.home(), new HomeActions(state.settings.home(), files, this));
        setBackground(Palette.now().bg());
        changed.addActionListener(e -> {
            changed.on(!changed.on());
            filter();
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("control F"), "find");
        getActionMap().put("find", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { search.requestFocusInWindow(); }
        });
        Stack top = new Stack();
        top.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(9, 14, 9, 14)));
        search.setToolTipText("An API with its own value, set in Set up scans, doesn't use the value here. A box saves by itself and turns green. Esc brings the old value back.");
        top.put(new ButtonRow(search, changed, more, where.line()), 0);
        top.put(where, 0);
        add(top, BorderLayout.NORTH);

        ticks = new KindTicks(new UsualKinds(state.settings, this::refresh), this::open);
        Stack left = new Stack();
        left.put(shared, 0);
        left.put(ticks, 0);
        JPanel side = Look.panel(Palette.now().panel());
        side.add(Look.scroll(left, Palette.now().panel()));
        side.setPreferredSize(new Dimension(320, 400));
        about.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(10, 14, 9, 14)));
        about.put(head, 0);
        about.put(new ButtonRow(Look.heading("Defaults for every API without its own value"), defaults), 9);
        list.setBorder(Look.pad(10, 14, 20, 14));
        JPanel right = Look.panel(Palette.now().bg());
        right.add(about, BorderLayout.NORTH);
        right.add(Look.scroll(list, Palette.now().bg()));
        add(Splits.sideBySide(side, right, 0));
        // file co the bi sua bang tay trong luc nguoi dung o tab khac
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) state.settings.home().checkFile();
        });
        fill();
        refresh();
    }

    private void open(ScanKind k) {
        kind = k;
        filter();
        refresh();
    }

    private void fill() { list.fill(kind, search.query(), changed.on()); }

    /** Danh sach khac han thi xem tu dau. Con dat lai gia tri thi giu cho dang xem. */
    private void filter() {
        fill();
        list.toTop();
    }

    private void defaults() {
        for (SettingGroup g : SettingsCatalog.groups()) for (Setting s : g.settings()) if (state.settings.isChanged(kind, s.key())) state.settings.reset(kind, s.key());
        fill();
        refresh();
    }

    private void changedOutside() {
        fill();
        state.refresh();
    }

    /** So gia tri dang khac mac dinh, ke ca gia tri rieng cua tung scan. */
    private int changes() { return state.settings.sharedCount() + Arrays.stream(ScanKind.values()).mapToInt(state.settings::ownCount).sum(); }

    @Override
    public void refresh() {
        where.refresh();
        list.refresh();
        shared.mark(kind == null);
        ticks.refresh(kind);
        head.show(kind);
        about.setVisible(kind != null);
        defaults.setVisible(kind != null && state.settings.ownCount(kind) > 0);
        int n = kind == null ? changes() : state.settings.ownCount(kind);
        changed.text(n == 0 ? "Changed only" : "Changed only (" + n + ")");
    }
}
