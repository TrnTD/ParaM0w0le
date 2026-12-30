package com.trntd.param0w0le.net;

/**
 * Ban tin goc ma Burp da gui va nhan, chua bi sua hay giai nen.
 * Engine khong biet ben trong la gi, chi giu ho de luc can thi hien hoac gui di dung ban goc.
 */
public interface Raw {

    Exchange read();

    /** Dung nhung byte may chu da gui, con nen neu may chu nen. Rong neu khong co tra loi. */
    default byte[] responseBytes() { return read().resp().bytes(); }

    /** Ban de giu lau, khong chiem bo nho. */
    Raw keep();

    /** Khi khong co ban goc cua Burp, vi du request khong duoc tra loi. */
    record InMemory(Exchange read) implements Raw {
        @Override
        public Raw keep() { return this; }
    }
}
