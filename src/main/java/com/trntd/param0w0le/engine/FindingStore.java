package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.Finding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** Moi ket qua tim duoc. Quet lai khong tao ket qua trung. */
public final class FindingStore {

    private final List<Finding> all = new CopyOnWriteArrayList<>();
    private final Set<String> keys = new HashSet<>();
    private int lastId;

    synchronized int nextId() { return ++lastId; }

    /** False neu ket qua nay da co. */
    synchronized boolean add(Finding f) {
        if (!keys.add(key(f))) return false;
        // hai scan chay song song co the lay so truoc ma ghi vao sau, nen phai chen dung cho
        int at = all.size();
        while (at > 0 && all.get(at - 1).id() > f.id()) at--;
        all.add(at, f);
        return true;
    }

    public List<Finding> all() { return all; }

    public Finding byId(int id) { return all.stream().filter(f -> f.id() == id).findFirst().orElse(null); }

    public List<Finding> of(int apiId) { return all.stream().filter(f -> f.apiId() == apiId).toList(); }

    /** Xoa han. Quet lai ma van con thi se duoc bao lai. */
    public synchronized void remove(Collection<Finding> which) {
        all.removeAll(which);
        for (Finding f : which) keys.remove(key(f));
    }

    /** Tra lai nhung ket qua vua xoa, dung thu tu cu. Ket qua da duoc tim thay lai thi bo qua. */
    public synchronized void restore(Collection<Finding> which) {
        List<Finding> next = new ArrayList<>(all);
        for (Finding f : which) if (keys.add(key(f))) next.add(f);
        next.sort(Comparator.comparing(Finding::id));
        all.clear();
        all.addAll(next);
        lastId = Math.max(lastId, next.isEmpty() ? 0 : next.get(next.size() - 1).id());
    }

    private static String key(Finding f) { return f.apiId() + "|" + f.groupKey(); }

    synchronized void removeApi(int apiId) {
        all.removeIf(f -> f.apiId() == apiId);
        keys.removeIf(k -> k.startsWith(apiId + "|"));
    }
}
