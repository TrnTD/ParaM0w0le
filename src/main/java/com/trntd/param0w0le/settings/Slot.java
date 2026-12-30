package com.trntd.param0w0le.settings;

/** Mot cho giu mot doan chu, vi du mot khoa trong file project cua Burp. */
public interface Slot {

    /** Null neu chua co gi. */
    String get();

    /** Null de xoa. */
    void set(String text);

    /** Chi giu trong bo nho, dung khi khong co Burp. */
    static Slot memory() {
        return new Slot() {
            private volatile String text;

            @Override
            public String get() { return text; }

            @Override
            public void set(String t) { text = t; }
        };
    }
}
