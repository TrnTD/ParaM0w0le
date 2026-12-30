package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.net.Exchange;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

/** Phat hien gia tri gui o request truoc lai hien ra trong response sau, tuc la may chu da luu no. */
final class StoredInputWatch {

    private final Deque<String> recent = new ArrayDeque<>();
    private final int capacity;
    private final Marker marker;
    private final String canary;

    StoredInputWatch(int capacity, Marker marker, String canary) {
        this.capacity = capacity;
        this.marker = marker;
        this.canary = canary;
    }

    /** Ten bi luu, hoac null. current la cac ten nam trong chinh request nay. */
    String check(Profile p, List<String> current, KnownNames known) {
        Exchange e = p.first();
        if (canary.isEmpty() || !e.resp().contains(canary)) return null;
        String sent = e.req().text();
        for (String name : recent) {
            if (current.contains(name) || known.contains(name)) continue;
            String mark = marker.fingerprint(name);
            if (e.resp().contains(mark) && !sent.contains(mark)) {
                recent.remove(name);
                return name;
            }
        }
        return null;
    }

    void sent(Collection<String> names) {
        for (String n : names) {
            recent.addLast(n);
            if (recent.size() > capacity) recent.removeFirst();
        }
    }
}
