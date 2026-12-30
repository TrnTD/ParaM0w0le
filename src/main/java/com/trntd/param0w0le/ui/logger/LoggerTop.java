package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.PickedBar;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.List;
import java.util.function.Consumer;

/** Phan tren bang Logger: cac o loc, cac nut, dong chu dem va nut cho dong dang chon. */
final class LoggerTop extends JPanel {

    private final FlatButton follow;
    private final FlatButton record;
    private final FlatButton export = new FlatButton("Export", null);
    private final PickedBar picked;
    private final WrapText note = new WrapText("");

    /** onExport nhan nut Export de mo menu ngay duoi no. */
    LoggerTop(LoggerFilters filters, LoggerEdits edits, BulkBar bulk, Runnable onFollow, Runnable onRecord, Consumer<JComponent> onExport) {
        super(new BorderLayout());
        follow = new FlatButton("Follow newest", onFollow);
        record = new FlatButton("Stop logging", onRecord);
        picked = new PickedBar(edits::mark, edits::note, edits::delete);
        export.addActionListener(e -> onExport.accept(export));
        export.setToolTipText("Save every row shown to a file");
        FlatButton clear = new FlatButton("Clear", edits::clear).tone(Tone.RED);
        clear.setToolTipText("Delete every request, also the ones the filters hide");
        List<Component> parts = filters.parts();
        parts.addAll(List.of(follow, record, export, clear));

        JPanel under = new JPanel(new BorderLayout(12, 0));
        under.setOpaque(false);
        under.setBorder(Look.pad(6, 0, 0, 0));
        // thang hang voi chu trong nut Clear filters
        note.setBorder(Look.pad(3, 0, 3, 0));
        under.add(filters.chips(), BorderLayout.WEST);
        under.add(note);
        under.add(Look.row(8, bulk, picked), BorderLayout.EAST);

        setOpaque(false);
        setBorder(Look.pad(12, 16, 8, 16));
        add(new ButtonRow(parts.toArray(Component[]::new)));
        add(under, BorderLayout.SOUTH);
    }

    void follow(boolean on) { follow.on(on); }

    void show(boolean logging, int rows, int chosen, boolean noted, String text) {
        record.text(logging ? "Stop logging" : "Start logging");
        export.setEnabled(rows > 0);
        picked.show(chosen, noted);
        note.text(text);
    }
}
