package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

/** Hoi cho luu, hoi truoc khi ghi de, va bao loi neu khong ghi duoc. */
public final class SaveFile {

    public interface Writer { void write(Path to) throws IOException; }

    private SaveFile() { }

    /** True neu da ghi xong. */
    public static boolean ask(JComponent near, String title, String suggested, Writer writer) {
        JFileChooser c = new JFileChooser();
        c.setDialogTitle(title);
        c.setSelectedFile(new File(suggested));
        if (c.showSaveDialog(near) != JFileChooser.APPROVE_OPTION) return false;
        File f = c.getSelectedFile();
        // nguoi dung quen go duoi file thi them vao
        if (!f.getName().contains(".")) f = new File(f.getParentFile(), f.getName() + suggested.substring(suggested.lastIndexOf('.')));
        if (f.exists() && JOptionPane.showConfirmDialog(near, f.getName() + " already exists. Replace it?", title,
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return false;
        try {
            writer.write(f.toPath());
            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(near, "Couldn't write the file: " + e.getMessage(), title, JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}
