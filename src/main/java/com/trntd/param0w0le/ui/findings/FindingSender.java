package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.util.Curl;
import com.trntd.param0w0le.ui.findings.export.ExportFormat;
import com.trntd.param0w0le.ui.findings.export.Facts;
import com.trntd.param0w0le.ui.findings.export.ReportText;
import com.trntd.param0w0le.ui.kit.SaveFile;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Dua ket qua di noi khac: cong cu cua Burp, clipboard, file, tab khac. */
public final class FindingSender {

    /** Mo qua nhieu tab trong Burp thi khong hoan tac duoc nen phai hoi. */
    private static final int MANY_TABS = 15;

    private final UiState state;
    private final JComponent near;

    public FindingSender(UiState state, JComponent near) {
        this.state = state;
        this.near = near;
    }

    void toRepeater(Exchange x, String name) {
        state.burp.toRepeater(x, Text.cut(name, 40));
        Toast.show(near, "Sent to Repeater");
    }

    void toIntruder(Exchange x) {
        state.burp.toIntruder(x);
        Toast.show(near, "Sent to Intruder");
    }

    void toOrganizer(Exchange x) {
        state.burp.toOrganizer(x);
        Toast.show(near, "Sent to Organizer");
    }

    void toRepeater(List<Finding> which) { each(which, "Repeater", f -> state.burp.toRepeater(Facts.main(f), Text.cut(f.name(), 40))); }

    void toIntruder(List<Finding> which) { each(which, "Intruder", f -> state.burp.toIntruder(Facts.main(f))); }

    void toOrganizer(List<Finding> which) { each(which, "Organizer", f -> state.burp.toOrganizer(Facts.main(f))); }

    private void each(List<Finding> which, String where, Consumer<Finding> send) {
        List<Finding> all = which.stream().filter(f -> Facts.main(f) != null).toList();
        if (all.size() > MANY_TABS && JOptionPane.showConfirmDialog(near, "This sends " + all.size() + " requests to " + where + ". Continue?",
                "Send to " + where, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        all.forEach(send);
        Toast.show(near, all.isEmpty() ? "No saved request to send" : (all.size() == 1 ? "Sent" : "Sent " + Text.plural(all.size(), "request")) + " to " + where);
    }

    void copyNames(List<Finding> which) { copyLines(which.stream().flatMap(f -> f.names().stream()).distinct().toList(), "name"); }

    void copyUrls(List<Finding> which) { copyLines(which.stream().map(f -> Facts.url(state.engine, f)).filter(u -> !u.isEmpty()).distinct().toList(), "URL"); }

    private void copyLines(List<String> lines, String word) {
        copy(String.join("\n", lines), lines.size() == 1 ? Text.capital(word) + " copied" : "Copied " + Text.plural(lines.size(), word));
    }

    void copyCurl(Exchange x) {
        Curl.of(x.req()).ifPresentOrElse(c -> copy(c, "curl command copied"),
                () -> Toast.show(near, "curl can't send this request exactly as it is. Send it to Repeater instead."));
    }

    /** Phai so sanh response cua tung ket qua, nen lam o luong khac. */
    void copyReport(List<Finding> which) {
        List<Finding> all = List.copyOf(which);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() { return ReportText.of(all, state.engine); }

            @Override
            protected void done() {
                try {
                    copy(get(), "Report copied");
                } catch (InterruptedException | ExecutionException e) {
                    Toast.show(near, "Couldn't write the report");
                }
            }
        }.execute();
    }

    void copy(String text, String said) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            Toast.show(near, said);
        } catch (IllegalStateException e) {
            // Windows: chuong trinh khac dang giu clipboard
            Toast.show(near, "The clipboard is busy, try again");
        }
    }

    /** Ba dang file cho mot danh sach. */
    List<JMenuItem> exports(Supplier<List<Finding>> which) {
        return Arrays.stream(ExportFormat.values()).map(f -> MenuButton.item(f.label, () -> export(which.get(), f))).toList();
    }

    private void export(List<Finding> which, ExportFormat format) {
        List<Finding> all = List.copyOf(which);
        String title = "Export " + Text.plural(all.size(), "find");
        Path[] to = new Path[1];
        if (SaveFile.ask(near, title, "param0w0le-findings." + format.extension, p -> to[0] = p)) write(to[0], all, format, title);
    }

    /** Bang chung co the len hang tram MB, nen ghi o luong khac. */
    private void write(Path to, List<Finding> all, ExportFormat format, String title) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                format.save(to, all, state.engine);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    Toast.show(near, "Exported " + Text.plural(all.size(), "find"));
                } catch (InterruptedException | ExecutionException e) {
                    Throwable why = e.getCause() == null ? e : e.getCause();
                    JOptionPane.showMessageDialog(near, "Couldn't write the file: " + why.getMessage(), title, JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    boolean hasApi(Finding f) { return f != null && state.engine.api(f.apiId()) != null; }

    void openApi(Finding f) {
        if (!hasApi(f)) return;
        state.select(f);
        state.go(UiState.View.APIS);
    }

    void showRequests(Finding f) {
        ApiEntry a = state.engine.api(f.apiId());
        if (a != null) state.showRequests(a);
    }
}
