package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Dung tab Findings that tren vai ket qua that. Input "alpha" co tren ca ba API, cac input khac chi tren API dau. */
final class Finds implements AutoCloseable {

    static final String[] NAMES = {"alpha", "bravo", "charlie", "delta", "echo"};

    final Lab lab;
    UiState state;
    MainTab tab;
    /** Tab APIs cung co mot cot chi tiet, nen chi tim trong man hinh nay. */
    FindingsView view;
    FindingTable table;

    Finds() {
        FakeSite site = new FakeSite(r -> {
            StringBuilder b = new StringBuilder("{\n\"items\": []");
            for (String n : NAMES) {
                if ((n.equals("alpha") || r.path().equals("/a0")) && FakeSite.param(r.query(), n) != null) b.append(",\n\"").append(n).append("\": 1");
            }
            return FakeSite.json(b.append("\n}").toString());
        });
        lab = new Lab(site).words(NAMES);
        lab.engine.add(List.of(api("/a0"), api("/a1"), api("/a2")), List.of(ScanKind.QUERY));
        lab.engine.start();
        lab.await();
    }

    private static Exchange api(String path) { return new Exchange(Lab.get(path + "?x=1"), Resp.none()); }

    /** Goi tren luong giao dien. */
    Finds open() { return open(false); }

    Finds open(boolean dark) {
        state = new UiState(lab.engine, lab.settings, DemoSite.burp(dark));
        tab = new MainTab(state);
        state.go(UiState.View.FINDINGS);
        view = find(tab, FindingsView.class, v -> true);
        table = find(view, FindingTable.class, t -> true);
        return this;
    }

    List<Finding> all() { return lab.engine.findings().all(); }

    Finding first(String name) { return all().stream().filter(f -> f.name().equals(name)).findFirst().orElseThrow(); }

    List<String> rows() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < table.getRowCount(); i++) out.add(table.at(i).first().name());
        return out;
    }

    List<String> picked() { return table.picked().stream().map(g -> g.first().name()).toList(); }

    void pick(String... names) {
        table.getSelectionModel().setValueIsAdjusting(true);
        table.clearSelection();
        for (String n : names) table.addRowSelectionInterval(rows().indexOf(n), rows().indexOf(n));
        table.getSelectionModel().setValueIsAdjusting(false);
    }

    static FilterBar bar(FindingsView v) { return v.filters; }

    void key(String key) { press(table, key); }

    static void press(JComponent c, String key) {
        Object name = c.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(key));
        c.getActionMap().get(name).actionPerformed(new ActionEvent(c, 0, key));
    }

    AbstractButton button(String start) { return button(view, start); }

    static AbstractButton button(Container in, String start) { return find(in, AbstractButton.class, b -> b.isVisible() && b.getText() != null && b.getText().startsWith(start)); }

    static <T extends Component> T find(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            T t = c instanceof Container k ? find(k, type, ok) : null;
            if (t != null) return t;
        }
        return null;
    }

    @Override
    public void close() {
        if (tab != null) tab.close();
        lab.engine.close();
    }
}
