package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.Ticked;
import com.trntd.param0w0le.ui.kit.Look;

import javax.swing.JComponent;
import java.awt.FontMetrics;
import java.util.List;

/** Nhung gi moi dong cua bang deu can biet luc ve, cap nhat mot lan cho moi nhip. */
final class TableView {

    private final JComponent on;
    private final Groups groups;
    final Ticked ticked;
    final Runs runs;
    private final TableMemory memory;
    ApiCols cols;
    Found found = new Found(List.of());
    boolean paused;
    /** Dang xep theo thu tu chay cua nhom. */
    boolean byOrder;
    /** Ket qua dang mo o phan duoi, null neu dang xem request goc. */
    Finding open;
    Spot over = Spot.NONE;

    TableView(JComponent on, Groups groups, Ticked ticked, Runs runs, TableMemory memory) {
        this.on = on;
        this.groups = groups;
        this.ticked = ticked;
        this.runs = runs;
        this.memory = memory;
        this.cols = ColFit.fit(on, 900, List.of(), found, false, java.util.Map.of());
    }

    /** Cac dong trong o Found cua API nay. */
    List<FoundLine> lines(ApiEntry a) { return FoundLine.of(found.list(a), found.wrong(a), memory.allFinds.contains(a.id()), memory.wrongOpen.contains(a.id())); }

    FontMetrics plain() { return on.getFontMetrics(Look.font()); }

    FontMetrics bold() { return on.getFontMetrics(Look.bold(0)); }

    /** So thu tu cua API phai xong truoc API nay, 0 neu khong phai cho ai. */
    int after(ApiEntry a) {
        ApiEntry first = groups.waitsFor(a);
        return first == null ? 0 : groups.members(groups.of(a)).indexOf(first) + 1;
    }
}
