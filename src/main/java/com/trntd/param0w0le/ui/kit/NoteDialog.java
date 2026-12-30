package com.trntd.param0w0le.ui.kit;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** Hop thoai go ghi chu cho mot hoac nhieu dong. */
public final class NoteDialog {

    private NoteDialog() { }

    /** Null neu nguoi dung bam Cancel. Chuoi rong nghia la xoa ghi chu. */
    public static String ask(JComponent near, String what, String now) {
        JTextArea text = new JTextArea(now, 5, 40);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(Look.font());
        SwingUtilities.invokeLater(text::requestFocusInWindow);
        int ok = JOptionPane.showConfirmDialog(near, new JScrollPane(text), "Note on " + what, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return ok == JOptionPane.OK_OPTION ? text.getText().strip() : null;
    }
}
