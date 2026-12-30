package com.trntd.param0w0le.log;

public enum LogLevel {
    FOUND("Found"), INFO("Info"), WARNING("Warning"), ERROR("Error"), DEBUG("Debug");

    public final String label;

    LogLevel(String label) { this.label = label; }
}
