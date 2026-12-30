package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Severity;

import javax.swing.JLabel;

/** Muc do nghiem trong: con bo mang chu cai dau, kem chu day du, de khong chi dua vao mau. */
public final class SeverityLabel {

    private SeverityLabel() { }

    public static JLabel of(Severity s) {
        JLabel l = Look.label(s.label, Look.bold(0), Palette.now().ink());
        l.setIcon(new Bug(s));
        l.setIconTextGap(6);
        return l;
    }
}
