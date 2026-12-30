package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.FileState;
import com.trntd.param0w0le.settings.SettingsHome;
import com.trntd.param0w0le.settings.SettingsImport;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.util.function.UnaryOperator;

/** Cac nut ve cho luu cai dat: file tren dia, va cai dat ban truoc de lai. Ham nao tra ve Runnable thi do la viec hoan tac. */
final class HomeActions {

    private static final String SUGGESTED = "param0w0le-settings.json";

    private final SettingsHome home;
    private final SettingsTransfer transfer;
    private final JComponent near;
    private final UnaryOperator<String> ask;

    HomeActions(SettingsHome home, SettingsTransfer transfer, JComponent near) { this(home, transfer, near, now -> choose(near, now)); }

    /** ask: hoi file, nhan duong dan dang dung va tra ve null neu nguoi dung bam Cancel. */
    HomeActions(SettingsHome home, SettingsTransfer transfer, JComponent near, UnaryOperator<String> ask) {
        this.home = home;
        this.transfer = transfer;
        this.near = near;
        this.ask = ask;
    }

    /** Khong can hoi "ghi de?", vi file da co noi dung khac thi se khong bi ghi cho toi khi nguoi dung chon. */
    private static String choose(JComponent near, String now) {
        JFileChooser c = new JFileChooser();
        c.setDialogTitle("Save settings to a file from now on");
        c.setFileFilter(new FileNameExtensionFilter("JSON files", "json"));
        c.setSelectedFile(new File(now.isEmpty() ? SUGGESTED : now));
        if (c.showSaveDialog(near) != JFileChooser.APPROVE_OPTION) return null;
        File f = c.getSelectedFile().getAbsoluteFile();
        return f.getName().contains(".") ? f.getPath() : f.getPath() + ".json";
    }

    void saveToFile() {
        String path = ask.apply(home.file().path());
        if (path != null) home.saveTo(path);
    }

    Runnable stopSavingToFile() {
        String path = home.file().path();
        home.stopSavingToFile();
        Runnable undo = () -> home.saveTo(path);
        Toast.undo(near, "Settings are saved in this project only. The file is still there", undo);
        return undo;
    }

    void tryAgain() { home.checkFile(); }

    Runnable overwriteFile() {
        FileState was = home.file();
        home.overwriteFile();
        Runnable undo = () -> home.putFileBack(was);
        if (was.raw() == null) Toast.show(near, "File written again"); else Toast.undo(near, "The file now has the settings of this project", undo);
        return undo;
    }

    Runnable useFile() {
        FileState was = home.file();
        SettingsImport in = was.found();
        if (in == null) return () -> { };
        Runnable undo = transfer.apply(in.json(), "Using the file, " + Text.plural(in.changes().size(), "setting") + " changed", () -> home.putFileBack(was));
        // nhung dong khong dung duoc trong file phai duoc don di, khong thi file van khac
        home.overwriteFile();
        return undo;
    }

    Runnable useOld() {
        SettingsImport in = home.old().offer();
        return in == null ? () -> { } : transfer.apply(in.json(), "Using the old settings, " + Text.plural(in.changes().size(), "setting") + " changed", () -> { });
    }

    Runnable deleteOld() {
        Runnable undo = home.old().delete();
        Toast.undo(near, "Old settings deleted", undo);
        return undo;
    }
}
