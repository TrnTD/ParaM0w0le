package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.net.Req;

/** Nhung thu chi Burp moi co. Trong test dung NONE. */
public interface Environment {

    /** Dia chi Burp Collaborator moi, null neu khong dung duoc. */
    String callbackAddress();

    /** May chu co goi ve dia chi nay chua. */
    boolean calledBack(String address);

    /** Chay active scan cua Burp tren doan [from, to) cua request. False neu khong ho tro. */
    boolean activeScan(Req req, int from, int to);

    Environment NONE = new Environment() {
        @Override
        public String callbackAddress() { return null; }

        @Override
        public boolean calledBack(String address) { return false; }

        @Override
        public boolean activeScan(Req req, int from, int to) { return false; }
    };
}
