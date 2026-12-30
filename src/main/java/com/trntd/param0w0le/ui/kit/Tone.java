package com.trntd.param0w0le.ui.kit;

import java.awt.Color;

/**
 * Mau chi danh cho cho can nguoi dung de y. Nut thuong la PLAIN, khong can dat mau.
 * ROSE: viec chinh cua man hinh, thu dang chon hoac dang bat, va ket qua tim thay. RED: xoa, dung han, loi.
 * GREEN: chay tiep thu dang dung, da xong. AMBER: canh bao, dang cho. BLUE: dang chay, tin thuong. VIOLET: dong debug.
 * Ban sang moi mau co ba sac: chu, nen nut dang bat, va sac tuoi de pha nen nhat. Ban toi hai sac dau la mot.
 * ToneTest do do tuong phan, doi so nao thi chay lai no.
 */
public enum Tone {
    BLUE(0x1f56dc, 0x1f5ee8, 0x3b82f6, 0x86b0ff, 0x4f8cff), GREEN(0x0b7644, 0x0c8049, 0x22c55e, 0x5fd69a, 0x2fbf78),
    AMBER(0xa04a00, 0xb85400, 0xffa51f, 0xf5b942, 0xe59a1c), RED(0xbe201c, 0xd42a22, 0xf24a3d, 0xff8f78, 0xf0553a),
    VIOLET(0x6d2fe0, 0x7440ea, 0x8b5cf6, 0xbba2ff, 0x8f6bff), ROSE(0xb4235a, 0xc62a64, 0xec4880, 0xfa93ad, 0xe8547c),
    PLAIN(0x25232d, 0x25232d, 0x9c95b6, 0xedebf2, 0x7a758c);

    private static final double TINT = 0.16;
    private static final double TINT_DARK = 0.23;
    private static final double MORE = 0.08;

    private final Color light;
    private final Color lightSolid;
    private final Color lightVivid;
    private final Color dark;
    private final Color darkVivid;

    Tone(int light, int lightSolid, int lightVivid, int dark, int darkVivid) {
        this.light = new Color(light);
        this.lightSolid = new Color(lightSolid);
        this.lightVivid = new Color(lightVivid);
        this.dark = new Color(dark);
        this.darkVivid = new Color(darkVivid);
    }

    /** Mau dam cho chu va net ve, doc duoc tren nen giao dien va tren tint(). */
    public Color strong() { return Palette.now().isDark() ? dark : light; }

    /** Nen cua nut chinh, chu tren do la onStrong(). */
    public Color solid() { return Palette.now().isDark() ? dark : lightSolid; }

    /** Sac tuoi, cho thanh tien do va cong tac. Khong dung cho chu. */
    public Color vivid() { return Palette.now().isDark() ? darkVivid : lightVivid; }

    /** Chu nam tren nen solid(), dung duoc ca tren strong(). */
    public Color onStrong() { return Palette.now().isDark() ? new Color(0x211f27) : Color.WHITE; }

    /** Nen nhat: cua nut dang bat, o trang thai, va voi PLAIN la nen cua moi nut thuong. */
    public Color tint(boolean hover) { return over((Palette.now().isDark() ? TINT_DARK : TINT) + (hover ? MORE : 0)); }

    /** Nen dam khi dua chuot vao. */
    Color solidHover() { return MarkColors.blend(Palette.now().ink(), solid(), 0.15); }

    /** Nen cua nut chua dung duoc. */
    Color faded() { return over(Palette.now().isDark() ? 0.10 : 0.07); }

    Color fadedText() { return MarkColors.blend(strong(), Palette.now().bg(), Palette.now().isDark() ? 0.6 : 0.5); }

    private Color over(double part) { return MarkColors.blend(vivid(), Palette.now().bg(), part); }
}
