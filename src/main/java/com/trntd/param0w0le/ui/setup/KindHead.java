package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

/** Mot scan lam gi, ten cu cua no trong Param Miner, va canh bao neu co. */
public final class KindHead extends Stack {

    private ScanKind shown;

    public void show(ScanKind k) {
        if (k == shown) return;
        shown = k;
        removeAll();
        if (k != null) {
            put(Look.row(8, Look.heading(k.label), Look.soft("Param Miner: " + k.originalName)), 0);
            put(new WrapText(k.description, Look.font(), Palette.now().ink()), 3);
            if (!k.warning.isEmpty()) put(new WrapText(k.warning, Look.font(), Palette.now().warn()), 3);
        }
        revalidate();
        repaint();
    }
}
