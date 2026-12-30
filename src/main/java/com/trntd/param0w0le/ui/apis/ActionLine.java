package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SetupIcon;
import com.trntd.param0w0le.ui.kit.SpreadRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.kit.UndoButton;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.BorderFactory;
import java.util.List;

/** Hang duoi bang: API nao dang duoc lam, no dang the nao, va cac nut cho no. Nut chay nam o cot Run cua bang, khong lap lai o day. */
final class ActionLine extends Stack {

    private final UiState state;
    private final WrapText title = new WrapText("", Look.bold(0), Palette.now().ink());
    private final WrapText say = new WrapText("");
    private final FlatButton setup;
    private final UndoButton undo;
    private final MenuButton more;

    ActionLine(UiState state, Runnable openSetup, MenuButton more) {
        this.state = state;
        this.more = more;
        setup = new FlatButton("Set up scans", openSetup);
        setup.setIcon(new SetupIcon());
        setup.setIconTextGap(7);
        setup.setToolTipText("Choose which scans run on this API, in what order and with which settings (Enter)");
        undo = new UndoButton(state.undo);
        Stack text = new Stack();
        text.put(title, 0);
        text.put(say, 0);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Palette.now().line()), Look.pad(5, 12, 5, 12)));
        put(new SpreadRow(text, 320, new ButtonRow(setup, undo, more)), 0);
    }

    void refresh() {
        List<ApiEntry> on = state.chosen();
        boolean idle = on.stream().allMatch(a -> Go.of(a).idle());
        // chua co gi de chay thi viec chinh la chon scan
        setup.tone(idle && !on.isEmpty() ? Tone.ROSE : Tone.PLAIN);
        setup.setEnabled(!on.isEmpty());
        more.setEnabled(!on.isEmpty());
        undo.refresh();
        if (on.isEmpty()) {
            title.text("Nothing to scan yet");
            say.text("Press Add APIs, or right-click a request in Burp and pick a scan.");
            return;
        }
        boolean one = on.size() == 1;
        title.text(one ? on.get(0).req().method() + " " + on.get(0).req().target() : on.size() + " APIs ticked");
        say.text(one ? place(on.get(0)) + (on.get(0).jobs().isEmpty() ? "Not started, no scans chosen." : Say.inTable(on, state.engine.paused())) : Say.inTable(on, state.engine.paused()));
    }

    /** "Number 2 in Checkout flow. ", kem API phai cho neu co. Rong neu khong o nhom nao. */
    private String place(ApiEntry a) {
        ApiGroup g = state.engine.groups().of(a);
        if (g == null) return "";
        List<ApiEntry> all = state.engine.groups().members(g);
        ApiEntry first = state.engine.groups().waitsFor(a);
        return "Number " + (all.indexOf(a) + 1) + " in " + g.name() + (first == null ? ". " : ", after number " + (all.indexOf(first) + 1) + " is done. ");
    }
}
