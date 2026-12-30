package com.trntd.param0w0le.model;

public enum Severity {
    HIGH("High"), MEDIUM("Medium"), LOW("Low"), INFO("Info");

    public final String label;

    Severity(String label) { this.label = label; }
}
