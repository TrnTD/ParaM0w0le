package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.model.Mark;

import java.awt.Color;

/** Mau cua tung muc danh dau, va nen dong da pha voi nen giao dien de chu van de doc. */
public final class MarkColors {

    private static final double LIGHT_MIX = 0.32;
    private static final double DARK_MIX = 0.38;

    private MarkColors() { }

    public static Color solid(Mark m) {
        return new Color(switch (m) {
            case NONE -> 0x000000;
            case RED -> 0xf0524f;
            case ORANGE -> 0xf59331;
            case YELLOW -> 0xf2cc2e;
            case GREEN -> 0x46b85c;
            case CYAN -> 0x2fbecb;
            case BLUE -> 0x4a86f0;
            case PINK -> 0xf58ab5;
            case MAGENTA -> 0xc355d9;
            case GRAY -> 0x95929e;
        });
    }

    /** Nen cho mot dong. Dong dang chon van phai nhan ra duoc nen mau dam hon. */
    public static Color row(Mark m, boolean selected, Color plain, Color picked) {
        if (m == Mark.NONE) return selected ? picked : plain;
        double mix = Palette.now().isDark() ? DARK_MIX : LIGHT_MIX;
        return blend(solid(m), plain, selected ? mix + 0.25 : mix);
    }

    public static Color blend(Color a, Color b, double part) {
        return new Color(mix(a.getRed(), b.getRed(), part), mix(a.getGreen(), b.getGreen(), part), mix(a.getBlue(), b.getBlue(), part));
    }

    private static int mix(int a, int b, double part) { return (int) Math.round(a * part + b * (1 - part)); }
}
