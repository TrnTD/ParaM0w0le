package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.SettingsDisk;
import com.trntd.param0w0le.settings.SettingsImport;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.SaveFile;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Xuat, nhap va dat lai ca bo cai dat. Viec nao cung hoan tac duoc. */
final class SettingsTransfer {

    private static final String TITLE = "Import settings";

    private final SettingsStore store;
    private final JComponent near;
    private final Runnable changed;

    SettingsTransfer(SettingsStore store, JComponent near, Runnable changed) {
        this.store = store;
        this.near = near;
        this.changed = changed;
    }

    void exportFile() {
        if (SaveFile.ask(near, "Export settings", "param0w0le-settings.json", to -> Files.writeString(to, SettingsImport.write(store)))) Toast.show(near, "Settings exported");
    }

    void importFile() {
        JFileChooser c = new JFileChooser();
        c.setDialogTitle(TITLE);
        if (c.showOpenDialog(near) != JFileChooser.APPROVE_OPTION) return;
        Path file = c.getSelectedFile().toPath();
        try {
            SettingsImport in = SettingsImport.read(store, SettingsDisk.text(SettingsDisk.read(file)));
            if (in.json() == null) JOptionPane.showMessageDialog(near, "This isn't a ParaM0w0le settings file.", TITLE, JOptionPane.ERROR_MESSAGE);
            else if (in.same()) JOptionPane.showMessageDialog(near, "Your settings already match this file.", TITLE, JOptionPane.INFORMATION_MESSAGE);
            else if (agreed(in)) apply(in.json(), "Imported " + Text.plural(in.changes().size(), "change"), () -> { });
        } catch (IOException e) {
            JOptionPane.showMessageDialog(near, "Couldn't read the file. " + SettingsDisk.why(e), TITLE, JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean agreed(SettingsImport in) {
        JTextArea text = new JTextArea(describe(in), 16, 60);
        text.setEditable(false);
        text.setFont(Look.font());
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setCaretPosition(0);
        Object[] choices = {in.changes().isEmpty() ? "Close" : "Import", "Cancel"};
        int picked = JOptionPane.showOptionDialog(near, new JScrollPane(text), TITLE, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
        return picked == 0 && !in.changes().isEmpty();
    }

    static String describe(SettingsImport in) {
        StringBuilder sb = new StringBuilder(in.changes().isEmpty() ? "Nothing in this file changes your settings.\n" : "These settings will change. Settings that aren't in the file go back to their default.\n\n");
        in.changes().forEach(x -> sb.append(x).append('\n'));
        if (!in.skipped().isEmpty()) sb.append("\nSkipped because they can't be used:\n\n");
        in.skipped().forEach(x -> sb.append(x).append('\n'));
        return sb.toString();
    }

    void resetAll() { apply("{\"shared\":{}}", "All settings are back to default", () -> { }); }

    /** alsoUndo chay sau khi cai dat cu da ve cho. Tra ve viec hoan tac. */
    Runnable apply(String json, String said, Runnable alsoUndo) {
        String before = store.toJson();
        store.replaceWith(json);
        changed.run();
        Runnable undo = () -> {
            store.replaceWith(before);
            alsoUndo.run();
            changed.run();
        };
        Toast.undo(near, said, undo);
        return undo;
    }
}
