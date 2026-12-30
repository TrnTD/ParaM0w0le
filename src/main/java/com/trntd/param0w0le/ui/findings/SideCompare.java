package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.Duo;
import com.trntd.param0w0le.ui.findings.compare.Comparison;
import com.trntd.param0w0le.ui.findings.compare.LineDiff;
import com.trntd.param0w0le.ui.findings.export.Facts;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Response binh thuong va response bi doi, canh nhau, cung cuon, cho khac to mau. */
final class SideCompare extends JPanel {

    private final MessageText left = new MessageText();
    private final MessageText right = new MessageText();
    private final JLabel leftNote = Look.soft("");
    private final JLabel rightNote = Look.soft("");
    private final JLabel count = Look.soft("");
    private final FlatButton back = new FlatButton("Previous change", () -> step(-1)).small();
    private final FlatButton next = new FlatButton("Next change", () -> step(1)).small();
    private final ButtonRow steps = new ButtonRow(back, next, count);
    private Exchange shown;
    private List<Integer> changes = List.of();
    private boolean cut;
    private int at = -1;
    private SwingWorker<Comparison, Void> working;

    SideCompare() {
        super(new BorderLayout());
        setBackground(Palette.now().panel());
        left.setLineWrap(false);
        right.setLineWrap(false);
        JScrollPane a = Look.scroll(left, Palette.now().raise());
        JScrollPane b = Look.scroll(right, Palette.now().raise());
        // hai ben da duoc chen dong trong cho cao bang nhau, nen dung chung mot thanh cuon doc
        b.getVerticalScrollBar().setModel(a.getVerticalScrollBar().getModel());
        add(Splits.sideBySide(Duo.side("Normal response", a, leftNote), Duo.side("Response with this input", b, rightNote), 0.5));
        steps.setBorder(Look.pad(4, 12, 4, 12));
        add(steps, BorderLayout.SOUTH);
    }

    void show(Exchange normal, Exchange x, String marker) {
        if (x == shown && x != null) return;
        shown = x;
        if (working != null) working.cancel(false);
        working = null;
        leftNote.setText(normal == null ? "" : Comparison.facts(normal.resp()));
        rightNote.setText(x == null ? "" : Comparison.facts(x.resp()));
        if (x == null || normal == null) {
            say(x == null ? "This find has no saved request." : "There is no normal response to compare with.");
            return;
        }
        if (Comparison.quick(normal, x)) {
            fill(Comparison.of(normal, x), Facts.utf8(marker));
            return;
        }
        say("Comparing...");
        working = new SwingWorker<>() {
            @Override
            protected Comparison doInBackground() { return Comparison.of(normal, x); }

            @Override
            protected void done() {
                // nguoi dung da mo bang chung khac trong luc tinh
                if (working != this) return;
                working = null;
                try {
                    fill(get(), Facts.utf8(marker));
                } catch (InterruptedException | ExecutionException e) {
                    say("Couldn't compare these responses. Look at them one at a time instead.");
                }
            }
        };
        working.execute();
    }

    private void say(String text) {
        changes = List.of();
        left.show(text, "");
        right.show("", "");
        describe();
    }

    private void fill(Comparison c, String marker) {
        if (c.lines().isEmpty()) {
            say("Both responses have the same text.");
            return;
        }
        List<LineDiff.Line> a = new ArrayList<>();
        List<LineDiff.Line> b = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        for (LineDiff.Line l : c.lines()) {
            if (l.mark() == ' ') {
                level(a, b);
                a.add(l);
                b.add(l);
            } else {
                if (a.size() == b.size() && (a.isEmpty() || a.get(a.size() - 1).mark() == ' ')) starts.add(a.size());
                (l.mark() == '-' ? a : b).add(l);
            }
        }
        level(a, b);
        changes = starts;
        cut = c.cut();
        at = -1;
        left.show(a, marker);
        right.show(b, marker);
        describe();
        if (!starts.isEmpty()) SwingUtilities.invokeLater(() -> { if (at < 0 && !changes.isEmpty()) step(1); });
    }

    /** Chen dong trong vao ben ngan hon, de hai ben luon thang hang. */
    private static void level(List<LineDiff.Line> a, List<LineDiff.Line> b) {
        while (a.size() < b.size()) a.add(new LineDiff.Line('~', ""));
        while (b.size() < a.size()) b.add(new LineDiff.Line('~', ""));
    }

    private void step(int by) {
        int n = changes.size();
        if (n == 0) return;
        at = at < 0 ? by > 0 ? 0 : n - 1 : Math.floorMod(at + by, n);
        left.jump(changes.get(at));
        right.jump(changes.get(at));
        describe();
    }

    private void describe() {
        int n = changes.size();
        steps.setVisible(n > 0);
        back.setEnabled(n > 1);
        next.setEnabled(n > 1);
        count.setText((n == 1 ? "1 change" : (Math.max(at, 0) + 1) + " of " + n + " changes") + (cut ? ". Only the first part is shown" : ""));
    }
}
