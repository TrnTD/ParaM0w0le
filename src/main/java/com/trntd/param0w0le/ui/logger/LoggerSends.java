package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SaveFile;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Curl;
import com.trntd.param0w0le.util.Text;

import javax.swing.JOptionPane;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Dua request ra ngoai Logger: sang cong cu khac cua Burp, vao clipboard, ra file. */
final class LoggerSends {

    private final UiState state;
    private final LoggerTable table;
    private final BulkBar bulk;
    /** Tach ra de test khong phai bam hop thoai. */
    Predicate<String> sure;
    Consumer<String> clipboard = s -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(s), null);

    LoggerSends(UiState state, LoggerTable table, BulkBar bulk) {
        this.state = state;
        this.table = table;
        this.bulk = bulk;
        this.sure = question -> JOptionPane.showConfirmDialog(table, question, "Send requests", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    void toRepeater() { send("Repeater", r -> state.burp.toRepeater(r.raw().read(), r.kind().label)); }

    void toIntruder() { send("Intruder", r -> state.burp.toIntruder(r.raw().read())); }

    void toOrganizer() { send("Organizer", r -> state.burp.toOrganizer(r.raw().read())); }

    private void send(String where, Bulk.Job job) {
        List<LoggedRequest> rows = table.pickedAll();
        // gui sang cong cu khac thi khong hoan tac duoc, nen nhieu qua thi hoi truoc
        if (rows.size() > BulkBar.FEW && !sure.test("Send " + Text.plural(rows.size(), "request") + " to " + where + "?")) return;
        bulk.run("Sending", rows, job, (cancelled, missed, error) -> {
            if (error != null) Toast.show(table, "Couldn't send: " + error);
            else if (cancelled) Toast.show(table, "Stopped. Some requests were already sent to " + where);
            else Toast.show(table, "Sent " + (rows.size() == 1 && missed == 0 ? "" : Text.plural(rows.size() - missed, "request") + " ") + "to " + where + missed(missed));
        });
    }

    private static String missed(int n) { return n == 0 ? "" : ". Burp no longer has " + Text.plural(n, "message"); }

    void copyRows() { copy("row", RowText::tabbed, "\n"); }

    void copyUrls() { copy("URL", LoggedRequest::url, "\n"); }

    void copyCurl() { copy("curl command", r -> Curl.of(r.raw().read().req()).orElse(""), "\n\n"); }

    private void copy(String what, Function<LoggedRequest, String> text, String between) {
        List<LoggedRequest> rows = table.pickedAll();
        List<String> out = new ArrayList<>();
        // chuoi rong: khong viet duoc dang nay cho dung y ban goc
        int[] skipped = new int[1];
        bulk.run("Copying", rows, r -> {
            String s = text.apply(r);
            if (s.isEmpty()) skipped[0]++; else out.add(s);
        }, (cancelled, missed, error) -> {
            String left = (skipped[0] == 0 ? "" : ". " + Text.plural(skipped[0], "request") + " left out, curl can't send them exactly") + missed(missed);
            if (cancelled || out.isEmpty()) {
                Toast.show(table, "Nothing copied" + left);
                return;
            }
            clipboard.accept(String.join(between, out));
            Toast.show(table, "Copied " + Text.plural(out.size(), what) + left);
        });
    }

    void export(ExportJob.Format format, List<LoggedRequest> rows) {
        if (rows.isEmpty() || bulk.busy()) return;
        Path[] to = new Path[1];
        SaveFile.ask(table, "Export " + Text.plural(rows.size(), "request"), "param0w0le-requests." + format.extension, f -> to[0] = f);
        if (to[0] != null) export(format, rows, to[0]);
    }

    void export(ExportJob.Format format, List<LoggedRequest> rows, Path to) {
        ExportJob job;
        try {
            job = new ExportJob(format, to);
        } catch (IOException e) {
            failed(e.getMessage());
            return;
        }
        bulk.run("Saving", rows, job, (cancelled, missed, error) -> {
            if (error != null) failed(error);
            else if (cancelled) Toast.show(table, "Export stopped, no file was written");
            else Toast.show(table, "Saved " + Text.plural(rows.size() - missed, "request") + " to " + to.getFileName() + missed(missed));
        });
    }

    private void failed(String why) { JOptionPane.showMessageDialog(table, "Couldn't write the file: " + why, "Export", JOptionPane.ERROR_MESSAGE); }
}
