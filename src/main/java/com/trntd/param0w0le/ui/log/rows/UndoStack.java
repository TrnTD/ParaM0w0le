package com.trntd.param0w0le.ui.log.rows;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Nhung lan xoa gan day, lan cuoi duoc hoan tac truoc. Co gioi han de khong giu mai thu da xoa. */
public final class UndoStack<T> {

    private static final int MAX_STEPS = 20;

    private final Deque<List<T>> steps = new ArrayDeque<>();
    private int rows;

    /** maxRows: tong so dong duoc giu. Lan xoa cuoi luon duoc giu du no lon hon. */
    public void push(List<T> gone, int maxRows) {
        if (gone.isEmpty()) return;
        steps.push(gone);
        rows += gone.size();
        while (steps.size() > 1 && (steps.size() > MAX_STEPS || rows > maxRows)) rows -= steps.removeLast().size();
    }

    public boolean isEmpty() { return steps.isEmpty(); }

    /** So dong cua lan xoa cuoi. */
    public int next() { return steps.isEmpty() ? 0 : steps.peek().size(); }

    public List<T> pop() {
        List<T> last = steps.pop();
        rows -= last.size();
        return last;
    }
}
