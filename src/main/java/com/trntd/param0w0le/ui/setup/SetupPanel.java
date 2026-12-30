package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.engine.ScanPlan;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.apis.Say;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.kit.SpreadRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.UndoButton;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Noi dung cua so Set up scans: tren la API nao va nut chay, trai la cac scan, phai la cai dat cua scan dang mo. */
public final class SetupPanel extends JPanel {

    private static final int FEW = 4;

    private final UiState state;
    private final RunButtons run;
    private final WrapText where = new WrapText("");
    private final WrapText title = new WrapText("", Look.bold(1), Palette.now().ink());
    private final WrapText names = new WrapText("");
    private final WrapText say = new WrapText("", Look.font(), Palette.now().ink());
    private final FlatButton copy;
    private final FlatButton clear;
    private final UndoButton undo;
    private final KindTicks ticks;
    final KindSettings settings;

    /** more: mo menu cua bang API duoi nut More. */
    public SetupPanel(UiState state, Setup act, Consumer<JComponent> more, Runnable clearTicks) {
        super(new BorderLayout());
        this.state = state;
        run = new RunButtons(state, act);
        copy = new FlatButton("Copy setup to...", () -> CopySetup.open(state, act, state.chosen().get(0), this));
        copy.setToolTipText("Use the same scans, order and settings on other APIs");
        clear = new FlatButton("Clear ticks", clearTicks);
        undo = new UndoButton(state.undo);
        Stack text = new Stack();
        text.put(where, 0);
        text.put(title, 0);
        text.put(names, 2);
        Stack head = new Stack();
        head.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(9, 12, 9, 12)));
        head.put(new SpreadRow(text, 300, new ButtonRow(run.resume, run.pause, run.stop, run.again, run.start, copy, clear, undo, new MenuButton("More", more))), 0);
        head.put(say, 5);
        ticks = new KindTicks(new ApiKinds(state, act), this::open);
        settings = new KindSettings(state, act);
        JPanel left = Look.panel(Palette.now().panel());
        left.add(Look.scroll(ticks, Palette.now().panel()));
        left.setPreferredSize(new Dimension(400, 400));
        settings.setPreferredSize(new Dimension(760, 400));
        setBackground(Palette.now().panel());
        add(head, BorderLayout.NORTH);
        add(Splits.sideBySide(left, settings, 0));
        bind("control Z", state.undo::undo);
        bind("control F", settings.search::requestFocusInWindow);
    }

    private void bind(String key, Runnable action) {
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private void open(ScanKind k) {
        state.kind = k;
        refresh();
    }

    public void refresh() {
        List<ApiEntry> on = state.chosen();
        if (on.isEmpty()) return;
        boolean one = on.size() == 1;
        where.text("Scans for " + (one ? on.get(0).req().service().origin() : "the ticked APIs"));
        title.text(one ? on.get(0).req().method() + " " + on.get(0).req().target() : on.size() + " APIs");
        names.setVisible(!one);
        names.text(on.stream().limit(FEW).map(a -> a.req().method() + " " + a.req().target()).collect(Collectors.joining("\n"))
                + (on.size() > FEW ? "\nand " + (on.size() - FEW) + " more" : ""));
        say.text(Say.of(on, state.engine.paused()));
        run.refresh();
        copy.setVisible(one);
        copy.setEnabled(one && state.engine.apis().size() > 1 && ScanPlan.hasSetup(on.get(0)));
        clear.setVisible(!one);
        undo.refresh();
        ticks.refresh(state.kind);
        settings.refresh();
    }
}
