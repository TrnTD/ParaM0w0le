package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Mark;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.util.List;

/** Bang khong co luoi, chi co duong ke mo duoi moi hang. */
public class FlatTable extends JTable {

    /** Cach hien mot o: chu, mau, font, icon. Null thi giu mac dinh. */
    public record Cell(String text, Color color, Font font, Icon icon) {

        public Cell(String text, Color color, Font font) { this(text, color, font, null); }

        public static Cell of(String text) { return new Cell(text, null, null); }

        public static Cell soft(String text) { return new Cell(text, Palette.now().soft(), null); }
    }

    public FlatTable(TableModel model) {
        super(model);
        Palette p = Palette.now();
        setFont(Look.font());
        setForeground(p.ink());
        setBackground(p.bg());
        setSelectionBackground(p.wash());
        setSelectionForeground(p.ink());
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setRowHeight(getFontMetrics(getFont()).getHeight() + 13);
        setFillsViewportHeight(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setDefaultRenderer(Object.class, new Renderer());
        getTableHeader().setDefaultRenderer(new Header());
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setBackground(p.bg());
        setAutoCreateColumnsFromModel(false);
    }

    /** Chu tu may chu co the bat dau bang <html>, khong cho Swing ve no nhu trang web. */
    @Override
    public JToolTip createToolTip() {
        JToolTip t = super.createToolTip();
        t.putClientProperty("html.disable", Boolean.TRUE);
        return t;
    }

    /** Mau danh dau cua dong dang hien thu row. Bang nao cho danh dau thi viet lai ham nay. */
    protected Mark markOf(int row) { return Mark.NONE; }

    public FlatTable widths(int... w) {
        for (int i = 0; i < w.length; i++) getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        return this;
    }

    private static final class Renderer extends DefaultTableCellRenderer {

        Renderer() { putClientProperty("html.disable", Boolean.TRUE); }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            Cell c = v instanceof Cell x ? x : Cell.of(String.valueOf(v));
            super.getTableCellRendererComponent(t, c.text, sel, false, row, col);
            setForeground(c.color == null ? t.getForeground() : c.color);
            setFont(c.font == null ? t.getFont() : c.font);
            setIcon(c.icon);
            Mark mark = t instanceof FlatTable f ? f.markOf(row) : Mark.NONE;
            setBackground(MarkColors.row(mark, sel, t.getBackground(), t.getSelectionBackground()));
            setToolTipText(c.text.length() > 40 ? c.text : null);
            setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(drop(t.getFontMetrics(t.getFont()), t.getFontMetrics(getFont())), 8, 0, 8)));
            return this;
        }

        /** Chu code va chu thuong canh giua rieng thi lech dong nhau, nen ha chu code xuong cho thang hang. */
        private static int drop(FontMetrics want, FontMetrics have) { return Math.max(0, (want.getAscent() - want.getDescent()) - (have.getAscent() - have.getDescent())); }
    }

    private static final class Header implements TableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            // dau mui ten cho biet dang sap xep theo cot nao
            var keys = t.getRowSorter() == null ? List.<RowSorter.SortKey>of() : t.getRowSorter().getSortKeys();
            boolean sorted = !keys.isEmpty() && keys.get(0).getColumn() == t.convertColumnIndexToModel(col);
            JLabel l = Look.soft(v + (!sorted ? "" : keys.get(0).getSortOrder() == SortOrder.ASCENDING ? " ▲" : " ▼"));
            l.setOpaque(true);
            l.setBackground(Palette.now().bg());
            l.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(5, 8, 5, 8)));
            ((JComponent) l).setToolTipText(l.getText());
            return l;
        }
    }
}
