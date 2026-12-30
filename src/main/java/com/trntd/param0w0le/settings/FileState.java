package com.trntd.param0w0le.settings;

/**
 * File cai dat dang ra sao. found: noi dung doc duoc khi file khac voi cai dat dang dung. raw: dung tung byte cua file luc do,
 * null neu khong doc duoc. problem: vi sao khong doc hoac ghi duoc.
 */
public record FileState(Kind kind, String path, SettingsImport found, byte[] raw, String problem) {

    public enum Kind {
        /** Chua chon file. */
        NONE,
        /** Dang doc file. */
        READING,
        /** File giong cai dat dang dung. */
        SAVED,
        /** File co gia tri khac. Chua ghi de, cho nguoi dung chon. */
        DIFFERENT,
        /** File khong con o do. */
        MISSING,
        /** File khong phai file cai dat. */
        BROKEN,
        /** Khong doc hoac khong ghi duoc. */
        FAILED
    }

    static FileState of(Kind kind, String path) { return new FileState(kind, path, null, null, ""); }

    static FileState failed(String path, String problem) { return new FileState(Kind.FAILED, path, null, null, problem); }
}
