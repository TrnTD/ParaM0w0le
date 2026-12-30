package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** O sua ten nhom ngay tren dong ten nhom. Enter hoac bam ra ngoai la luu, Escape la bo. */
final class NameEditor {

    private final ApiGrid grid;
    private final GroupActions act;
    private ApiGroup group;
    private JTextField box;

    NameEditor(ApiGrid grid, GroupActions act) {
        this.grid = grid;
        this.act = act;
    }

    boolean open() { return box != null; }

    void open(ApiGroup g) {
        close(true);
        if (grid.indexOf(g) < 0) return;
        grid.see(grid.indexOf(g));
        Palette p = Palette.now();
        group = g;
        box = new JTextField(g.name());
        box.setFont(Look.bold(4));
        box.setBackground(p.raise());
        box.setForeground(p.ink());
        box.setCaretColor(p.ink());
        box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(p.accent()), Look.pad(0, 5, 0, 5)));
        box.getAccessibleContext().setAccessibleName("Group name");
        box.addActionListener(e -> close(true));
        box.registerKeyboardAction(e -> close(false), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_FOCUSED);
        box.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { close(true); }
        });
        grid.add(box);
        place();
        box.selectAll();
        box.requestFocusInWindow();
    }

    /** Bang vua doi dong thi o sua ten di theo nhom cua no. */
    void place() {
        if (box == null) return;
        Rectangle r = grid.nameBox(group);
        if (r == null) close(true); else box.setBounds(r);
    }

    void close(boolean save) {
        if (box == null) return;
        JTextField was = box;
        // bo truoc khi go khoi bang, vi luc go thi focusLost goi lai ham nay
        box = null;
        grid.remove(was);
        if (save) act.rename(group, was.getText().strip());
        grid.requestFocusInWindow();
        grid.repaint();
    }
}
