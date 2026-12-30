package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.io.IOException;
import java.util.List;

/** Chay viec tren nhieu request. Vai dong thi lam ngay, nhieu thi lam o luong phu va hien tien do kem nut dung. */
final class BulkBar extends JPanel {

    /** It hon hoac bang so nay thi lam ngay, nguoi dung khong kip thay cho. */
    static final int FEW = 20;

    private final JLabel label = Look.label("");
    private Bulk running;

    BulkBar() {
        super(new FlowLayout(FlowLayout.LEFT, 8, 0));
        setOpaque(false);
        add(label);
        add(new FlatButton("Cancel", () -> {
            if (running != null) running.stop();
        }).small());
        setVisible(false);
    }

    boolean busy() { return running != null; }

    /** doing: vi du "Saving". Moi luc chi chay mot viec, dang ban thi bo qua. */
    void run(String doing, List<LoggedRequest> rows, Bulk.Job job, Bulk.Done done) {
        if (busy()) return;
        if (rows.size() <= FEW) {
            try {
                done.tell(false, Bulk.now(rows, job), null);
            } catch (IOException e) {
                done.tell(false, 0, e.getMessage());
            }
            return;
        }
        show(doing, 0, rows.size());
        running = new Bulk(rows, job, n -> show(doing, n, rows.size()), (cancelled, missed, error) -> {
            running = null;
            setVisible(false);
            done.tell(cancelled, missed, error);
        });
        setVisible(true);
        running.execute();
    }

    private void show(String doing, int done, int of) { label.setText(String.format("%s %,d of %,d requests...", doing, done, of)); }
}
