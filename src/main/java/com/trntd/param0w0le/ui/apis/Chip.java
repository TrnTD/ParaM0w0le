package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.ui.kit.FlatButton;

import javax.swing.Icon;
import java.util.function.IntFunction;

/** Mot muc loc: hinh, ten, va bao nhieu API. Khong co API nao thi mo di va khong bam duoc. */
final class Chip extends FlatButton {

    private final IntFunction<Icon> icon;
    private int count = -1;

    /** icon: hinh theo so API, null neu khong co hinh. flip: doi bo loc. then: ve lai. */
    Chip(IntFunction<Icon> icon, Runnable flip, Runnable then) {
        super("", Style.TAB, () -> {
            flip.run();
            then.run();
        });
        this.icon = icon;
        small();
        setIconTextGap(6);
    }

    void show(String name, int n, boolean on) {
        text(name.isEmpty() ? String.valueOf(n) : name + " " + n);
        // dang bat ma het API thi van phai tat duoc
        setEnabled(n > 0 || on);
        on(on);
        if (n == count) return;
        count = n;
        if (icon == null) return;
        setIcon(icon.apply(n));
        setDisabledIcon(getIcon());
    }
}
