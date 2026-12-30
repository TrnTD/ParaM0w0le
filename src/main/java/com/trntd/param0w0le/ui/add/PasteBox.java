package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Dimension;
import java.util.List;

/** O dan request, lenh curl hoac URL. Doc ngay khi dan de nguoi dung biet no hieu dung chua. */
final class PasteBox extends Stack {

    private final Runnable onChange;
    private final JTextArea paste = new JTextArea(4, 40);
    private final JCheckBox https = ScanPicks.box("Use HTTPS when the text doesn't say", true);
    private final WrapText good = new WrapText("");
    private final WrapText bad = new WrapText("", Look.font(), Palette.now().bad());
    private List<Req> read = List.of();
    private String problem = "";

    PasteBox(Runnable onChange) {
        this.onChange = onChange;
        Palette p = Palette.now();
        paste.setFont(Look.code());
        paste.setBackground(p.raise());
        paste.setForeground(p.ink());
        paste.setCaretColor(p.ink());
        paste.setBorder(Look.pad(6, 8, 6, 8));
        paste.getAccessibleContext().setAccessibleName("Request, curl commands or URLs");
        paste.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { parse(); }

            @Override
            public void removeUpdate(DocumentEvent e) { parse(); }

            @Override
            public void changedUpdate(DocumentEvent e) { }
        });
        https.addActionListener(e -> parse());
        JScrollPane ps = new JScrollPane(paste);
        ps.setBorder(BorderFactory.createLineBorder(p.line()));
        ps.setPreferredSize(new Dimension(400, 84));
        put(Look.heading("Or paste a request, curl commands, or one URL per line"), 0);
        put(ps, 6);
        put(https, 4);
        put(good, 2);
        put(bad, 2);
        good.setVisible(false);
        bad.setVisible(false);
    }

    private void parse() {
        problem = "";
        try {
            read = PastedRequests.read(paste.getText(), https.isSelected());
        } catch (Bad e) {
            read = List.of();
            problem = e.getMessage();
        }
        good.text(read.isEmpty() ? "" : "Read as " + (read.size() == 1 ? "" : Text.plural(read.size(), "request") + ", first ")
                + read.get(0).method() + " " + Text.cut(read.get(0).service().origin() + read.get(0).target(), 100)
                + (read.get(0).body().isEmpty() ? "" : " with a body of " + Text.plural(read.get(0).body().length(), "byte")));
        bad.text(problem);
        good.setVisible(!read.isEmpty());
        bad.setVisible(!problem.isEmpty());
        revalidate();
        onChange.run();
    }

    void text(String t) { paste.setText(t); }

    List<Req> requests() { return read; }

    /** Rong neu doc duoc het. */
    String problem() { return problem; }
}
