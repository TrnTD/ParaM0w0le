package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.PathSetting;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import java.io.File;

/** Hop chon file hoac thu muc cho mot cai dat la duong dan. */
final class PathBrowse {

    private PathBrowse() { }

    /** Null neu nguoi dung bam Cancel. */
    static String ask(PathSetting path, JComponent near, String now) {
        JFileChooser c = new JFileChooser();
        c.setFileSelectionMode(path.folder() ? JFileChooser.DIRECTORIES_ONLY : JFileChooser.FILES_ONLY);
        c.setDialogTitle(path.folder() ? "Pick the folder with one list for each domain" : "Pick a text file");
        File at = new File(path.folder() ? now.replace(PathSetting.DOMAIN, "x") : now).getParentFile();
        if (at != null) c.setCurrentDirectory(at);
        if (c.showOpenDialog(near) != JFileChooser.APPROVE_OPTION) return null;
        return c.getSelectedFile().getPath() + (path.folder() ? File.separator + PathSetting.DOMAIN : "");
    }
}
