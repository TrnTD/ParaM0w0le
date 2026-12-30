package com.trntd.param0w0le.ui.kit;

/** Nut Undo luon hien, mo di khi khong co gi. Dua chuot vao thi noi se hoan tac viec gi. */
public final class UndoButton extends FlatButton {

    private final Undos steps;

    public UndoButton(Undos steps) {
        super("Undo", steps::undo);
        this.steps = steps;
        refresh();
    }

    public void refresh() {
        setEnabled(!steps.isEmpty());
        String tip = steps.isEmpty() ? "Nothing to undo" : "Undo: " + steps.next() + " (Ctrl+Z)";
        if (!tip.equals(getToolTipText())) setToolTipText(tip);
    }
}
