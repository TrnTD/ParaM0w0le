package com.trntd.param0w0le.scan.guess;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Hang doi cac nhom ten. Nhom bi nghi ngo duoc chia doi va dua len dau hang. */
final class NameBatches {

    /** fresh = nhom moi lay tu danh sach, chua duoc tinh vao tien do. */
    record Batch(List<String> names, boolean fresh) { }

    private final Deque<Batch> queue = new ArrayDeque<>();
    private final int size;

    NameBatches(int size) { this.size = size; }

    void add(List<String> names) {
        for (int i = 0; i < names.size(); i += size) {
            queue.addLast(new Batch(new ArrayList<>(names.subList(i, Math.min(names.size(), i + size))), true));
        }
    }

    void split(List<String> names) {
        int half = names.size() / 2;
        queue.addFirst(new Batch(new ArrayList<>(names.subList(0, half)), false));
        queue.addFirst(new Batch(new ArrayList<>(names.subList(half, names.size())), false));
    }

    Batch next() { return queue.pollFirst(); }

    boolean isEmpty() { return queue.isEmpty(); }
}
