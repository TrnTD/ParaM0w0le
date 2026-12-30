package com.trntd.param0w0le.model;

/** Mau danh dau mot dong, cung bo mau va ten voi Burp. */
public enum Mark {
    NONE("None"), RED("Red"), ORANGE("Orange"), YELLOW("Yellow"), GREEN("Green"), CYAN("Cyan"), BLUE("Blue"),
    PINK("Pink"), MAGENTA("Magenta"), GRAY("Gray");

    public final String label;

    Mark(String label) { this.label = label; }
}
