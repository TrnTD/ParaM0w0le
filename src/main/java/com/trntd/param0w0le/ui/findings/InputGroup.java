package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mot dong trong bang: cung mot input tim thay tren mot hoac nhieu API. Khong bao gio rong. */
public record InputGroup(String key, List<Finding> all) {

    public static List<InputGroup> of(Collection<Finding> finds) {
        Map<String, List<Finding>> groups = new LinkedHashMap<>();
        for (Finding f : finds) groups.computeIfAbsent(f.groupKey(), k -> new ArrayList<>()).add(f);
        return groups.entrySet().stream().map(e -> new InputGroup(e.getKey(), e.getValue())).toList();
    }

    public Finding first() { return all.get(0); }

    public int size() { return all.size(); }

    /** API moi tim thay sau chua co mau, nen lay mau dau tien co that. */
    public Mark mark() { return all.stream().map(f -> f.tag().mark()).filter(m -> m != Mark.NONE).findFirst().orElse(Mark.NONE); }

    public String note() { return noteOf(all); }

    public int wrong() { return (int) all.stream().filter(Finding::falsePositive).count(); }

    long hosts() { return all.stream().map(Finding::host).distinct().count(); }

    public boolean allWrong() { return wrong() == size(); }

    /** Ghi chu khac nhau thi gop lai, de sua chung khong lam mat cai nao. */
    static String noteOf(Collection<Finding> finds) {
        return String.join("\n", finds.stream().map(f -> f.tag().note()).filter(n -> !n.isEmpty()).distinct().toList());
    }
}
