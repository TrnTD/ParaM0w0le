package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Level;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;
import com.trntd.param0w0le.ui.kit.Columns;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;

/** Moi muc cai dat theo nhom, xep thanh nhieu cot, co the loc. */
public final class SettingsList extends Columns {

    private static final int COLUMN = 305;
    private static final int APART = 34;
    private static final int GROUP_GAP = 18;
    /** Nhom dai hon the nay trong khung cua mot scan thi duoc tach sang cot ben canh. */
    private static final int LONG = 8;

    private final SettingsStore store;
    private Consumer<String> before = k -> { };
    private final List<Runnable> refreshers = new ArrayList<>();

    public SettingsList(SettingsStore store) {
        super(COLUMN, APART);
        this.store = store;
    }

    /** Goi truoc moi lan doi mot gia tri dung chung, kem ten muc, de noi nao can thi nho lai ma hoan tac. */
    public void beforeChange(Consumer<String> r) { before = r; }

    /** kind = null: moi muc. Co kind: chi nhung muc scan do dung. */
    public void fill(ScanKind kind, String query, boolean changedOnly) { fill(Level.shared(store, kind, k -> before.accept(k)), kind, query, changedOnly); }

    /** level: tang dang sua. */
    public void fill(Level level, ScanKind kind, String query, boolean changedOnly) {
        removeAll();
        refreshers.clear();
        for (SettingGroup g : SettingsCatalog.groups()) group(g.name(), kind == null ? users(g) : "", g, level, kind, query, changedOnly);
        if (kind == null && changedOnly) {
            // gia tri rieng cua tung scan cung la thu nguoi dung da doi, khong hien ra day thi khong ai thay
            for (ScanKind k : ScanKind.values()) {
                boolean first = true;
                Level own = Level.shared(store, k, x -> before.accept(x));
                for (SettingGroup g : SettingsCatalog.groups()) {
                    if (group(first ? "Default for " + k.label : "", "", g, own, k, query, true)) first = false;
                }
            }
        }
        if (kind == null && !changedOnly) leftOut(query);
        if (getComponentCount() == 0) {
            put(new WrapText(changedOnly && query.isEmpty()
                    ? kind == null ? "Every setting is at its default." : "Every setting is at its default here."
                    : query.isEmpty() ? "This scan has no settings of its own." : "No setting matches this search."), 0, false);
        }
        revalidate();
        repaint();
    }

    /** Nhom nay danh cho loai scan nao, rong neu dung chung cho ca extension. */
    private static String users(SettingGroup g) {
        long guess = g.kinds().stream().filter(ScanKind::guesses).count();
        return g.kinds().isEmpty() ? "" : guess * 2 > g.kinds().size() ? "guess scans" : "other checks";
    }

    /** True neu co them it nhat mot muc. */
    private boolean group(String title, String who, SettingGroup g, Level level, ScanKind kind, String query, boolean changedOnly) {
        List<Setting> rows = new ArrayList<>();
        List<Setting> chips = new ArrayList<>();
        for (Setting s : g.settings()) {
            if (kind != null && !g.usedBy(s, kind)) continue;
            if (changedOnly && !level.isChanged(s.key())) continue;
            if (!matches(title + " " + g.name() + " " + s.key() + " " + s.label() + " " + s.chip() + " " + s.help() + " " + g.note(), query)) continue;
            (s.chip().isEmpty() ? rows : chips).add(s);
        }
        if (rows.isEmpty() && chips.isEmpty()) return false;
        if (!title.isEmpty()) head(title, who);
        if (!g.note().isEmpty()) put(new WrapText(g.note(), Look.font(-1), Palette.now().soft()), 2, true);
        boolean joined = !title.isEmpty();
        boolean mayBreak = kind != null && rows.size() > LONG;
        for (int i = 0; i < rows.size(); i++) {
            SettingRow r = put(new SettingRow(level, rows.get(i)), 0, i == 0 ? joined : !mayBreak);
            refreshers.add(r::refresh);
        }
        if (!chips.isEmpty()) {
            SettingChips c = put(new SettingChips(level, chips), 0, joined || !rows.isEmpty());
            refreshers.add(c::refresh);
        }
        return true;
    }

    private void head(String title, String who) {
        put(Look.row(7, Look.heading(title), Look.label(who, Look.font(-1), Palette.now().soft())), GROUP_GAP, false);
    }

    /** Moi tu deu phai co, khong can dung thu tu. */
    private static boolean matches(String text, String query) {
        String low = text.toLowerCase();
        for (String word : query.toLowerCase().split("\\s+")) if (!low.contains(word)) return false;
        return true;
    }

    private void leftOut(String query) {
        boolean first = true;
        for (Map.Entry<String, String> e : SettingsCatalog.LEFT_OUT.entrySet()) {
            if (!matches(e.getKey() + " " + e.getValue(), query)) continue;
            if (first) head("Left out on purpose", "from Param Miner");
            first = false;
            Stack s = put(new Stack(), 0, true);
            s.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(6, 0, 6, 0)));
            s.put(Look.label(e.getKey()), 0);
            s.put(new WrapText(e.getValue(), Look.font(-1), Palette.now().soft()), 1);
        }
    }

    /** Ve dau danh sach. Goi khi mo scan khac, API khac, hoac loc lai. */
    public void toTop() { scrollRectToVisible(new Rectangle(0, 0, 1, 1)); }

    public void refresh() { refreshers.forEach(Runnable::run); }
}
