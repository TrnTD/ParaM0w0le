package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.Finding;

import java.util.ArrayList;
import java.util.List;

/** Mot dong trong o Found. find: ket qua mo ra khi bam, null o dong MORE va FOLD. n: so cai ma dong MORE hoac FOLD gom lai. open: dong do dang mo. */
record FoundLine(Kind kind, Finding find, int n, boolean open) {

    enum Kind {
        GOOD,
        /** Bi danh dau bao nham, co nut Restore. */
        WRONG,
        /** Dong "2 more", bam vao de hien het. Dang mo thi la "Show less". */
        MORE,
        /** Dong "3 false positives", bam vao de mo ra. */
        FOLD
    }

    /** Qua so nay thi chi hien MOST - 1 cai va dong "n more". */
    private static final int MOST = 4;
    /** Bao nham it thi nam nguyen cho cu, nhieu hon thi gom lai de dong API khong qua cao. */
    private static final int FEW = 2;

    /** Bam vao thi mo ra hoac dong lai, khong mo ket qua nao. */
    boolean folds() { return kind == Kind.MORE || kind == Kind.FOLD; }

    /** all: nguoi dung da bam "n more". open: nguoi dung da mo dong gom cac cai bao nham. */
    static List<FoundLine> of(List<Finding> good, List<Finding> wrong, boolean all, boolean open) {
        List<FoundLine> out = new ArrayList<>();
        int n = good.size() + wrong.size();
        if (!wrong.isEmpty() && wrong.size() <= FEW && (all || n <= MOST)) {
            List<Finding> both = new ArrayList<>(good);
            both.addAll(wrong);
            both.sort(Finding.PLACE);
            both.forEach(f -> out.add(one(f)));
            if (n > MOST) out.add(new FoundLine(Kind.MORE, null, n - MOST + 1, true));
            return out;
        }
        boolean cut = good.size() > MOST;
        good.stream().limit(cut && !all ? MOST - 1 : good.size()).forEach(f -> out.add(one(f)));
        if (cut) out.add(new FoundLine(Kind.MORE, null, good.size() - MOST + 1, all));
        if (wrong.isEmpty()) return out;
        out.add(new FoundLine(Kind.FOLD, null, wrong.size(), open));
        if (open) wrong.forEach(f -> out.add(one(f)));
        return out;
    }

    private static FoundLine one(Finding f) { return new FoundLine(f.falsePositive() ? Kind.WRONG : Kind.GOOD, f, 1, false); }
}
