package com.trntd.param0w0le.ui.apis;

/** Cac cot cua bang API, tu trai qua phai. number: canh phai. */
enum Col {
    TICK("", false), ORDER("Order", false), METHOD("Method", false), PATH("Path", false), SCANS("Scans", false), FOUND("Found", false),
    SENT("Requests", true), STATUS("Status", true), LENGTH("Length", true), RUN("Run", false), SETUP("", false);

    final String title;
    final boolean number;

    Col(String title, boolean number) {
        this.title = title;
        this.number = number;
    }

    /** Bam ten cot de sap xep, keo mep de doi be rong. */
    boolean named() { return this != RUN && !title.isEmpty(); }
}
