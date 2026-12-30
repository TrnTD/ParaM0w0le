package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.kit.Clicks;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Spans;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Khung log luc dong: mot dong mong co tin moi nhat va so thu dang de y. Bam vao dau cung mo lai duoc.
 * Thong bao ngan cung hien o day, de khong bao gio che request va response.
 */
final class LogStrip extends JPanel {

    private static final int SAID_MS = 8_000;

    private final Spans last = new Spans("   ");
    private final Spans counts = new Spans(", ");
    private final Spans said = new Spans("");
    private final FlatButton act = new FlatButton("", this::act).tone(Tone.ROSE);
    private final CardLayout cards = new CardLayout();
    private final JPanel middle = new JPanel(cards);
    private final Timer timer = new Timer(SAID_MS, e -> quiet());
    private Runnable action;

    LogStrip(Runnable open) {
        super(new BorderLayout(10, 0));
        setBackground(Palette.now().panel());
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Palette.now().line()), Look.pad(2, 8, 2, 14)));
        add(new LogToggle(false, open), BorderLayout.WEST);
        act.setBorder(Look.pad(1, 9, 1, 9));
        act.setFocusable(false);
        middle.setOpaque(false);
        middle.add(last, "last");
        middle.add(Look.row(10, said, act), "said");
        add(middle);
        add(counts, BorderLayout.EAST);
        timer.setRepeats(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        for (Component c : new Component[]{this, last, counts}) Clicks.on(c, open);
    }

    /** button rong thi khong co nut. */
    void say(String text, String button, Runnable todo) {
        said.show(List.of(new Span(text, Palette.now().ink(), true)));
        action = todo;
        act.text(button);
        act.setVisible(!button.isEmpty());
        cards.show(middle, "said");
        timer.restart();
    }

    private void act() {
        Runnable todo = action;
        quiet();
        if (todo != null) todo.run();
    }

    void quiet() {
        timer.stop();
        action = null;
        cards.show(middle, "last");
    }

    void show(LogEntry e, ToIntFunction<LogLevel> count) {
        List<Span> line = new ArrayList<>();
        if (e == null) {
            line.add(Span.soft("Nothing in the log yet"));
        } else {
            line.add(Span.soft(LogText.TIME.format(e.time())));
            line.add(new Span(e.text(), LogCell.ink(e), false));
            if (e.apiId() != 0) line.add(Span.soft(e.run() == null ? e.api() : e.run().kind().label + " on " + e.api()));
        }
        last.show(line);
        List<Span> n = new ArrayList<>();
        int found = count.applyAsInt(LogLevel.FOUND);
        int warnings = count.applyAsInt(LogLevel.WARNING);
        int errors = count.applyAsInt(LogLevel.ERROR);
        if (found > 0) n.add(Span.of(String.format("%,d found", found), LevelTone.of(LogLevel.FOUND), false));
        if (warnings > 0) n.add(Span.of(Text.plural(warnings, "warning"), LevelTone.of(LogLevel.WARNING), false));
        if (errors > 0) n.add(Span.of(Text.plural(errors, "error"), LevelTone.of(LogLevel.ERROR), false));
        counts.show(n);
    }
}
