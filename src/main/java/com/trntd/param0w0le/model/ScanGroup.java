package com.trntd.param0w0le.model;

public enum ScanGroup {
    GUESS("Guess hidden inputs"),
    CACHE("Check for cache poisoning"),
    SERVER("Check server behaviour");

    public final String label;

    ScanGroup(String label) { this.label = label; }
}
