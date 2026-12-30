package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Chep bo scan, thu tu va cai dat rieng cua mot API sang cac API khac. Khong tu chay gi. */
public final class CopySetup extends JPanel {

    private final List<ApiEntry> all;
    private final Set<ApiEntry> picked = new HashSet<>();
    private final DefaultListModel<ApiEntry> shown = new DefaultListModel<>();
    private final JList<ApiEntry> list = new JList<>(shown);
    private final SearchField search = new SearchField("Search method, host or path", 26, this::filter);
    private final FlatButton every = new FlatButton("", this::every).small();
    private final FlatButton go;

    CopySetup(UiState state, Setup act, ApiEntry from, Runnable close) {
        super(new BorderLayout());
        all = state.engine.apis().stream().filter(a -> a != from)
                .sorted(Comparator.comparing((ApiEntry a) -> a.req().service().origin()).thenComparing(a -> a.req().path()).thenComparing(ApiEntry::id)).toList();
        Palette p = Palette.now();
        setBackground(p.panel());
        go = new FlatButton("Copy", FlatButton.Style.PRIMARY, () -> {
            close.run();
            act.copy(from, all.stream().filter(picked::contains).toList());
        });
        String scans = from.jobs().isEmpty() ? "no scans" : from.jobs().stream().map(j -> j.kind().label).collect(Collectors.joining(", "));
        int own = from.own().count();
        Stack top = new Stack();
        top.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(12, 16, 10, 16)));
        top.put(new WrapText("Copies " + scans + (own == 0 ? "" : " and " + Text.plural(own, "own setting")) + " from " + from.label()
                + ". This replaces what the APIs you pick have now. Nothing starts by itself.", Look.font(), p.ink()), 0);
        top.put(new ButtonRow(search, every), 10);
        add(top, BorderLayout.NORTH);

        boolean hosts = all.stream().map(a -> a.req().service().origin()).distinct().count() > 1 || !all.isEmpty() && !all.get(0).req().service().origin().equals(from.req().service().origin());
        list.setCellRenderer(new CopyRow(picked::contains, hosts));
        list.setBackground(p.bg());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int i = list.locationToIndex(e.getPoint());
                if (SwingUtilities.isLeftMouseButton(e) && i >= 0 && list.getCellBounds(i, i).contains(e.getPoint())) toggle(shown.get(i));
            }
        });
        list.getInputMap().put(KeyStroke.getKeyStroke("SPACE"), "tick");
        list.getActionMap().put("tick", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { if (list.getSelectedValue() != null) toggle(list.getSelectedValue()); }
        });
        add(Look.scroll(list, p.bg()));

        JPanel foot = Look.panel(p.panel());
        foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, p.line()), Look.pad(10, 16, 10, 16)));
        foot.add(Look.row(8, new FlatButton("Cancel", close), go), BorderLayout.EAST);
        add(foot, BorderLayout.SOUTH);
        filter();
    }

    public static void open(UiState state, Setup act, ApiEntry from, JComponent near) {
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(near), "Copy setup to other APIs", Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(new CopySetup(state, act, from, d::dispose));
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.setSize(860, 560);
        d.setLocationRelativeTo(near);
        d.setVisible(true);
    }

    private void toggle(ApiEntry a) {
        if (!picked.remove(a)) picked.add(a);
        describe();
    }

    /** API dang bi loc di van giu dau tick. */
    private void filter() {
        String q = search.query();
        shown.clear();
        for (ApiEntry a : all) if (a.label().toLowerCase().contains(q) || (a.req().method() + " " + a.req().url()).toLowerCase().contains(q)) shown.addElement(a);
        describe();
    }

    private List<ApiEntry> now() { return java.util.Collections.list(shown.elements()); }

    private void every() {
        List<ApiEntry> on = now();
        if (picked.containsAll(on)) on.forEach(picked::remove); else picked.addAll(on);
        describe();
    }

    private void describe() {
        List<ApiEntry> on = now();
        every.setEnabled(!on.isEmpty());
        every.text(!on.isEmpty() && picked.containsAll(on) ? "Clear all shown" : "Pick all " + on.size() + " shown");
        go.setEnabled(!picked.isEmpty());
        go.text(picked.isEmpty() ? "Copy" : "Copy to " + Text.plural(picked.size(), "API"));
        list.repaint();
    }
}
