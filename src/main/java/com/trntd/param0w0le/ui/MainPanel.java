package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.apis.ApisView;
import com.trntd.param0w0le.ui.findings.FindingsView;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.ui.log.LogPanel;
import com.trntd.param0w0le.ui.logger.LoggerView;
import com.trntd.param0w0le.ui.settings.SettingsView;
import com.trntd.param0w0le.util.Text;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Toan bo noi dung tab: thanh tren, bon man hinh, nhat ky o duoi. */
final class MainPanel extends JPanel implements Refreshable, LogPanel.Dock {

    private static final int LOG_HEIGHT = 210;

    private final UiState state;
    private final TopBar top;
    private final CardLayout cards = new CardLayout();
    private final JPanel views = new JPanel(cards);
    private final Map<UiState.View, Refreshable> all = new EnumMap<>(UiState.View.class);
    private final LogPanel log;
    private final ApisView apis;
    private final JSplitPane split;
    private final int divider;
    /** Chieu cao khung log truoc khi thu gon hoac phong to, am neu dang o co thuong. */
    private int before = -1;

    MainPanel(UiState state) {
        super(new BorderLayout());
        this.state = state;
        setBackground(Palette.now().bg());
        top = new TopBar(state);
        add(top, BorderLayout.NORTH);
        apis = new ApisView(state);
        put(UiState.View.APIS, apis);
        put(UiState.View.FINDINGS, new FindingsView(state));
        put(UiState.View.LOGGER, new LoggerView(state));
        put(UiState.View.SETTINGS, new SettingsView(state));
        log = new LogPanel(state, this);
        // dong san thi lan xep dau tien da la dong mong, khong nhay tu to xuong nho
        log.setPreferredSize(new Dimension(800, log.isCollapsed() ? log.closedHeight() : LOG_HEIGHT));
        views.setPreferredSize(new Dimension(800, 520));
        split = Splits.stacked(views, log, 1);
        divider = split.getDividerSize();
        if (log.isCollapsed()) {
            split.setDividerSize(0);
            before = LOG_HEIGHT;
        }
        log.setMinimumSize(new Dimension(220, log.closedHeight()));
        add(split);
        Toast.home(this, log::say);
        show(state.view());
    }

    private <T extends JPanel & Refreshable> void put(UiState.View v, T panel) {
        all.put(v, panel);
        views.add(panel, v.name());
    }

    void show(UiState.View v) {
        top.show(v);
        cards.show(views, v.name());
    }

    @Override
    public void refresh() {
        top.refresh();
        all.get(state.view()).refresh();
        log.refresh();
        announce();
    }

    /** Chi ket qua moi dang de bao. Khung log dang mo thi no da hien san o do. */
    private void announce() {
        List<Finding> fresh = state.takeFresh();
        if (fresh.isEmpty()) return;
        Finding f = fresh.get(fresh.size() - 1);
        log.say("Found " + f.name() + " on " + Text.cut(f.api(), 80) + (fresh.size() > 1 ? " and " + (fresh.size() - 1) + " more" : ""), "Show", () -> state.open(f));
    }

    /** Goi truoc khi dung lai giao dien hoac go extension. */
    void close() {
        Toast.home(null, null);
        apis.close();
        log.close();
    }

    /** Khung log dong thi khong con vach ngan de keo, bam vao dong mong do la mo lai. */
    @Override
    public void collapsed(boolean v) {
        split.setDividerSize(v ? 0 : divider);
        move(v, split.getHeight() - log.closedHeight());
    }

    @Override
    public void maximised(boolean v) { move(v, 0); }

    /** Dua vach ngan toi cho moi, va nho chieu cao cu cua khung log de tra lai du cua so da doi co. */
    private void move(boolean on, int to) {
        if (on) {
            // chua ai keo vach thi getDividerLocation() la -1, nen phai do chinh khung log
            if (before < 0) before = log.getHeight();
            views.setMinimumSize(new Dimension(0, 0));
            split.setDividerLocation(to);
        } else if (before >= 0) {
            split.setDividerLocation(Math.max(0, split.getHeight() - before - divider));
            before = -1;
        }
    }
}
