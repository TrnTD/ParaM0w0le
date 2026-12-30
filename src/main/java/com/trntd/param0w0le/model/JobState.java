package com.trntd.param0w0le.model;

public enum JobState {
    /** READY: da tick nhung chua bam Start, khong gui gi. */
    READY, WAITING, RUNNING, DONE, STOPPED, FAILED, SKIPPED;

    public boolean over() { return this == DONE || this == STOPPED || this == FAILED || this == SKIPPED; }

    /** Dang chay hoac dang xep hang. */
    public boolean busy() { return this == WAITING || this == RUNNING; }
}
