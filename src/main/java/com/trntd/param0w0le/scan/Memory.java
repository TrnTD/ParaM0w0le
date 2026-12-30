package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.scan.guess.KeyExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Nhung gi cac scan dung chung: ten da bao, tu da hoc, target da kiem tra. */
public final class Memory {

    private static final int MAX_WORDS = 50_000;

    private final Set<String> reportedNames = ConcurrentHashMap.newKeySet();
    private final Set<String> checkedTargets = ConcurrentHashMap.newKeySet();
    private final Set<String> learned = ConcurrentHashMap.newKeySet();

    public boolean reported(String name) { return reportedNames.contains(name); }

    public void remember(String name) { reportedNames.add(name); }

    /** True o lan dau tien, false khi target nay da duoc scan kia nhan. */
    public boolean claimTarget(String key) { return checkedTargets.add(key); }

    public void releaseTarget(String key) { checkedTargets.remove(key); }

    public void releaseTargets(String prefix) { checkedTargets.removeIf(k -> k.startsWith(prefix)); }

    public void learn(Resp r) {
        if (learned.size() >= MAX_WORDS) return;
        learned.addAll(KeyExtractor.fromResponse(r));
        learned.addAll(KeyExtractor.words(r.text()));
    }

    public List<String> learned() { return new ArrayList<>(learned); }

    public void clear() {
        reportedNames.clear();
        checkedTargets.clear();
    }
}
