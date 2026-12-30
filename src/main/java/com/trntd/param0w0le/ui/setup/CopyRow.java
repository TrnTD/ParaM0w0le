package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.apis.RowPaint;
import com.trntd.param0w0le.ui.apis.ScanWords;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Spans;
import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.TickBox;
import com.trntd.param0w0le.ui.kit.Tone;

import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Predicate;

/** Mot API trong hop thoai chep, kem bo scan no dang co de biet se mat gi. */
final class CopyRow extends JPanel implements ListCellRenderer<ApiEntry> {

    private static final int METHOD = 44;
    private static final int PATH = 108;

    private final Predicate<ApiEntry> picked;
    private final boolean hosts;
    private ApiEntry api;
    private boolean at;

    CopyRow(Predicate<ApiEntry> picked, boolean hosts) {
        this.picked = picked;
        this.hosts = hosts;
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends ApiEntry> list, ApiEntry v, int i, boolean selected, boolean focus) {
        api = v;
        at = selected && list.isFocusOwner();
        getAccessibleContext().setAccessibleName(v.label() + (picked.test(v) ? ", picked" : ""));
        setToolTipText(v.req().url());
        return this;
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(100, getFontMetrics(Look.font()).getHeight() + 10); }

    @Override
    protected void paintComponent(Graphics g) {
        Palette p = Palette.now();
        Graphics2D g2 = RowPaint.start(g);
        g2.setColor(picked.test(api) || at ? p.wash() : p.bg());
        g2.fillRect(0, 0, getWidth(), getHeight());
        FontMetrics m = g2.getFontMetrics(Look.font());
        int y = 5 + m.getAscent();
        TickBox.paint(g2, 15, (getHeight() - TickBox.SIZE) / 2, picked.test(api) ? TickBox.State.ON : TickBox.State.OFF, "", true);
        RowPaint.text(g2, api.req().method(), Look.bold(-2), p.soft(), METHOD, y, PATH - METHOD - 4);
        int half = PATH + (getWidth() - PATH) * 55 / 100;
        RowPaint.text(g2, (hosts ? api.req().service().origin() : "") + api.req().target(), Look.font(), p.ink(), PATH, y, half - PATH - 12);
        List<Span> now = api.active() ? List.of(Span.of("Running, will be stopped", Tone.AMBER, false)) : ScanWords.summary(api, false, 0);
        Spans.paint(g2, now, "", Look.font(), half, y, getWidth() - half - 12);
        g2.dispose();
    }
}
