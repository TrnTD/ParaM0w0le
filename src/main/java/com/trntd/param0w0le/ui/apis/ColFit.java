package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.JComponent;
import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Tinh be rong cot: vua chu dai nhat cua cot, phan du chia cho cac cot chu, thieu cho thi cot dai nhat nhuong truoc. */
final class ColFit {

    private static final int LEAST = 150;
    private static final int PATH_MOST = 620;
    private static final int SCANS_MOST = 450;
    private static final Map<Col, Integer> SHARE = Map.of(Col.PATH, 3, Col.SCANS, 2, Col.FOUND, 1);

    private ColFit() { }

    private static List<Col> shown(int width, boolean groups) {
        List<Col> out = new ArrayList<>(List.of(Col.values()));
        if (!groups) out.remove(Col.ORDER);
        if (width < 1250) out.remove(Col.LENGTH);
        if (width < 1150) out.remove(Col.STATUS);
        if (width < 1050) out.remove(Col.SENT);
        return out;
    }

    /** on: de do chu theo dung font. own: be rong nguoi dung da tu keo. */
    static ApiCols fit(JComponent on, int width, Collection<ApiEntry> apis, Found found, boolean groups, Map<Col, Integer> own) {
        FontMetrics m = on.getFontMetrics(Look.font());
        FontMetrics bold = on.getFontMetrics(Look.bold(0));
        FontMetrics code = on.getFontMetrics(FoundCell.nameFont());
        List<Col> shown = shown(width, groups);
        Map<Col, Integer> w = new EnumMap<>(Col.class);
        w.put(Col.TICK, ApiCols.TICK_AT + 26);
        w.put(Col.ORDER, Math.max(96, m.stringWidth(Col.ORDER.title) + 48));
        for (Col c : List.of(Col.METHOD, Col.SENT, Col.STATUS, Col.LENGTH)) w.put(c, m.stringWidth(c.title + " ▲") + ApiCols.GAP + 6);
        // nut "..." cua nhom nam trong cot Length, dong nhom bo trong cot nay. Khong co cot Length thi phai chua cho rieng
        w.put(Col.RUN, RowButtons.RUN + (groups && !shown.contains(Col.LENGTH) ? RowButtons.MENU : 0));
        w.put(Col.SETUP, RowButtons.SETUP);

        int path = LEAST;
        int scans = LEAST;
        int name = 60;
        int effect = 0;
        for (ApiEntry a : apis) {
            path = Math.max(path, bold.stringWidth(a.req().target()) + 18);
            if (!a.jobs().isEmpty()) scans = Math.max(scans, Math.max(m.stringWidth(ScanWords.longest(a)), ScanBar.widest(m)) + 18 + Dot.ROOM);
            for (Finding f : found.list(a)) {
                name = Math.max(name, code.stringWidth(f.name()));
                effect = Math.max(effect, m.stringWidth(f.title()));
            }
            // tinh ca cai bao nham, khong thi vua danh dau xong cac cot da xe dich
            for (Finding f : found.wrong(a)) {
                name = Math.max(name, code.stringWidth(f.name()));
                effect = Math.max(effect, Math.max(m.stringWidth(f.title()), FoundCell.wrongWidth(m)));
            }
        }
        name = Math.min(name, 260) + 10;
        path = Math.min(path, PATH_MOST);
        int slim = Math.max(LEAST, name + Bug.WIDTH + 14 + type(m) + ApiCols.GAP);
        int full = slim + Math.min(effect, 420) + 12;
        w.put(Col.PATH, path);
        w.put(Col.SCANS, Math.min(SCANS_MOST, groups ? Math.max(scans, 265) : scans));
        w.put(Col.FOUND, slim);
        int rest = shown.stream().mapToInt(w::get).sum() - slim;
        int spare = Math.max(0, path - 420);
        if (effect > 0 && rest - spare <= width - full) {
            w.put(Col.FOUND, full);
            w.merge(Col.PATH, -Math.max(0, rest - (width - full)), Integer::sum);
        }
        own.forEach((c, v) -> { if (shown.contains(c)) w.put(c, v); });
        share(w, shown, own, width, groups);

        int[] x = new int[Col.values().length];
        int[] wide = new int[x.length];
        int at = 0;
        for (Col c : Col.values()) {
            x[c.ordinal()] = at;
            if (!shown.contains(c)) continue;
            wide[c.ordinal()] = w.get(c);
            at += w.get(c);
        }
        return new ApiCols(shown, x, wide, name, effect > 0 && w.get(Col.FOUND) >= full, groups);
    }

    /** Cho cua chu "Header", "Cookie"... */
    static int type(FontMetrics m) { return m.stringWidth("Header") + 10; }

    /** Tong cac cot phai vua khit be rong cua bang. */
    private static void share(Map<Col, Integer> w, List<Col> shown, Map<Col, Integer> own, int width, boolean groups) {
        int room = width - shown.stream().mapToInt(w::get).sum();
        List<Col> flex = SHARE.keySet().stream().filter(c -> !own.containsKey(c)).sorted().toList();
        if (room > 0 && !flex.isEmpty()) {
            int sum = flex.stream().mapToInt(SHARE::get).sum();
            int all = room;
            for (Col c : flex) w.merge(c, all * SHARE.get(c) / sum, Integer::sum);
        } else if (room < 0) {
            for (Col c : List.of(Col.PATH, Col.SCANS, Col.FOUND, Col.PATH, Col.SCANS)) {
                int least = c == Col.SCANS && groups ? 200 : c == Col.FOUND ? 110 : LEAST;
                int give = Math.min(-room, Math.max(0, w.get(c) - least));
                w.merge(c, -give, Integer::sum);
                room += give;
            }
        }
        // con lech vai pixel do chia, hoac nguoi dung keo cot qua rong: cot duong dan chiu
        int off = width - shown.stream().mapToInt(w::get).sum();
        w.put(Col.PATH, Math.max(100, w.get(Col.PATH) + off));
    }
}
