package com.trntd.param0w0le.ui.kit;

import java.util.ArrayDeque;
import java.util.Deque;

/** Cac viec co the hoan tac, moi nhat truoc, moi viec co ten. Nut Undo va Ctrl+Z dung chung nen khong lam hai lan. */
public final class Undos {

    private static final int MAX = 50;

    /** setup: viec chuan bi scan, het y nghia khi da bam Start. */
    private record Step(String what, boolean setup, Runnable undo) { }

    private final Deque<Step> steps = new ArrayDeque<>();

    /** what: viec vua lam, vi du "Add Headers to GET /cart". Tra ve ham hoan tac dung viec nay, goi lan hai thi khong lam gi. */
    public Runnable push(String what, Runnable undo) { return push(new Step(what, false, undo)); }

    public Runnable setup(String what, Runnable undo) { return push(new Step(what, true, undo)); }

    private Runnable push(Step s) {
        steps.push(s);
        if (steps.size() > MAX) steps.removeLast();
        return () -> {
            if (steps.remove(s)) s.undo.run();
        };
    }

    /** Da gui request roi thi khong con gi de hoan tac o phan chuan bi. */
    public void started() { steps.removeIf(Step::setup); }

    public boolean isEmpty() { return steps.isEmpty(); }

    /** Ten viec se duoc hoan tac, rong neu khong co. */
    public String next() { return steps.isEmpty() ? "" : steps.peek().what; }

    public void undo() { if (!steps.isEmpty()) steps.pop().undo.run(); }
}
