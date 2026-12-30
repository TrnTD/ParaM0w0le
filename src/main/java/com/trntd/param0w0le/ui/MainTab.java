package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;

/** Tab gan vao Burp. Giu nhip cap nhat, va dung lai giao dien khi Burp doi mau hoac co chu. */
public final class MainTab extends JPanel {

    private static final int TICK_MS = 300;

    private final UiState state;
    private final Timer timer = new Timer(TICK_MS, e -> tick());
    private final HeldMouse mouse = new HeldMouse(this, this::tick);
    private MainPanel panel;
    private boolean rebuilding;

    public MainTab(UiState state) {
        super(new BorderLayout());
        this.state = state;
        state.wire(v -> panel.show(v), () -> panel.refresh());
        rebuild();
        timer.start();
    }

    /** Khong ve gi khi tab dang bi che, hay khi nguoi dung dang bam do: tha chuot ra thi ve ngay. */
    void tick() { if (isShowing() && !mouse.held()) panel.refresh(); }

    private void rebuild() {
        rebuilding = false;
        Palette.dark(state.burp.dark());
        Look.codeFont(state.burp.codeFont());
        if (panel != null) panel.close();
        removeAll();
        panel = new MainPanel(state);
        add(panel);
        panel.refresh();
        revalidate();
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        // constructor cua JPanel goi ham nay khi chua co state
        if (state == null || rebuilding) return;
        rebuilding = true;
        SwingUtilities.invokeLater(this::rebuild);
    }

    public void close() {
        timer.stop();
        mouse.close();
        panel.close();
    }
}
