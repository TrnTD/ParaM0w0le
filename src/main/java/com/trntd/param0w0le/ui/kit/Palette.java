package com.trntd.param0w0le.ui.kit;


import java.awt.Color;

/** Bang mau sang va toi. Doi theo giao dien cua Burp. accent, ok, warn, bad trung voi ROSE, GREEN, AMBER, RED cua Tone. */
public record Palette(Color bg, Color panel, Color raise, Color line, Color ink, Color soft,
                      Color accent, Color accentInk, Color wash, Color track, Color off,
                      Color ok, Color warn, Color bad, Color add, Color del, Color focus) {

    /** Ban sang chi co mot nen trang, cac khung ngan nhau bang duong ke. Tron nhieu sac xam nhin rat ban. */
    private static final Palette LIGHT = new Palette(c(0xffffff), c(0xffffff), c(0xffffff), c(0xdcd9e4), c(0x25232d), c(0x625e6d),
            c(0xb4235a), c(0xffffff), c(0xfdeaf0), c(0xebe9f1), c(0xb3afc0),
            c(0x0b7644), c(0xa04a00), c(0xbe201c), c(0xd9efe7), c(0xf9ded6), c(0x2f62c9));

    private static final Palette DARK = new Palette(c(0x211f27), c(0x2a2831), c(0x35323e), c(0x474351), c(0xedebf2), c(0xaba6b8),
            c(0xfa93ad), c(0x2b1119), c(0x4a2c38), c(0x403d4a), c(0x64606f),
            c(0x5fd69a), c(0xf5b942), c(0xff8f78), c(0x23443d), c(0x54302a), c(0x8db4ff));

    private static volatile Palette now = LIGHT;

    private static Color c(int rgb) { return new Color(rgb); }

    public static Palette now() { return now; }

    public boolean isDark() { return this == DARK; }

    public static void dark(boolean dark) { now = dark ? DARK : LIGHT; }
}
