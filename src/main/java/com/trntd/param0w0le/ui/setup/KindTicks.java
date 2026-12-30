package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ScanGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Danh sach moi loai scan theo nhom, tick de chay va bam ten de mo cai dat. */
public final class KindTicks extends Stack {

    private final KindModel model;
    private final WrapText tip = new WrapText("");
    private final List<KindRow> rows = new ArrayList<>();

    public KindTicks(KindModel model, Consumer<ScanKind> onOpen) {
        this.model = model;
        tip.setBorder(Look.pad(9, 12, 6, 12));
        put(tip, 0);
        for (ScanGroup g : ScanGroup.values()) {
            WrapText title = new WrapText(g.label);
            title.setBorder(Look.pad(8, 12, 3, 12));
            put(title, 0);
            for (ScanKind k : ScanKind.in(g)) rows.add(put(new KindRow(k, model, onOpen), 0));
        }
    }

    /** open: scan dang mo cai dat, null neu khong co. */
    public void refresh(ScanKind open) {
        tip.text(model.tip());
        for (KindRow r : rows) r.show(model.face(r.kind()), r.kind() == open);
    }
}
