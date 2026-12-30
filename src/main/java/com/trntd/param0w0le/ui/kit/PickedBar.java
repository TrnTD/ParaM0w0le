package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Mark;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import java.awt.BorderLayout;
import java.util.function.Consumer;

/** Ba nut cho cac dong dang chon: to mau, ghi chu, xoa. Luon hien de nguoi dung biet la co, chua chon gi thi mo di. */
public final class PickedBar extends JPanel {

    private final FlatButton highlight = new FlatButton("Highlight", this::openMarks);
    private final FlatButton note;
    private final FlatButton delete;
    private final Consumer<Mark> pick;

    public PickedBar(Consumer<Mark> pick, Runnable note, Runnable delete) {
        super(new BorderLayout());
        this.pick = pick;
        this.note = new FlatButton("Add note", note);
        this.delete = new FlatButton("Delete", delete).tone(Tone.RED);
        highlight.setToolTipText("Colour the selected rows");
        this.note.setToolTipText("Write a note on the selected rows (Ctrl+M)");
        this.delete.setToolTipText("Delete the selected rows (Delete). Ctrl+Z brings them back");
        setOpaque(false);
        add(Look.row(6, highlight, this.note, this.delete));
        show(0, false);
    }

    /** picked la so dong dang chon, noted la trong do co ghi chu. */
    public void show(int picked, boolean noted) { show(picked, noted, picked > 1 ? String.format("Delete %,d", picked) : "Delete"); }

    /** what: chu tren nut xoa, khi mot dong gom nhieu thu. */
    public void show(int picked, boolean noted, String what) {
        highlight.setEnabled(picked > 0);
        note.setEnabled(picked > 0);
        delete.setEnabled(picked > 0);
        note.text(noted ? "Edit note" : "Add note");
        delete.text(what);
    }

    private void openMarks() { marks(highlight, pick); }

    /** Bang mau mo ngay duoi mot nut. */
    public static void marks(JComponent under, Consumer<Mark> pick) {
        JPopupMenu m = new JPopupMenu();
        for (JMenuItem i : RowMenu.marks(pick)) m.add(i);
        m.show(under, 0, under.getHeight() + 2);
    }
}
