package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntFunction;

/** Danh sach nhom, va toi luot API nao trong nhom. Khong tu khoa, ScanEngine giu khoa khi goi. */
final class GroupBook {

    private final IntFunction<ApiEntry> api;
    private final List<ApiGroup> groups = new CopyOnWriteArrayList<>();

    /** api: tim API theo so, null neu no da bi xoa. */
    GroupBook(IntFunction<ApiEntry> api) { this.api = api; }

    List<ApiGroup> all() { return groups; }

    ApiGroup of(ApiEntry a) { return groups.stream().filter(g -> g.has(a)).findFirst().orElse(null); }

    /** Cac API con trong danh sach, theo thu tu chay. */
    List<ApiEntry> members(ApiGroup g) { return g.ids().stream().map(api::apply).filter(Objects::nonNull).toList(); }

    void leave(Collection<ApiEntry> which) {
        List<Integer> out = which.stream().map(ApiEntry::id).toList();
        for (ApiGroup g : groups) if (g.ids().stream().anyMatch(out::contains)) g.ids(g.ids().stream().filter(i -> !out.contains(i)).toList());
    }

    /** Dat cac API nay vao nhom, ngay truoc API before. before = null la cuoi nhom. */
    void put(ApiGroup g, List<ApiEntry> which, ApiEntry before) {
        leave(which);
        List<Integer> next = new ArrayList<>(g.ids());
        int at = before == null ? -1 : next.indexOf(before.id());
        next.addAll(at < 0 ? next.size() : at, which.stream().map(ApiEntry::id).toList());
        g.ids(next);
        if (!groups.contains(g)) groups.add(g);
    }

    static boolean scanning(ApiEntry a) { return a.jobs().stream().anyMatch(j -> j.state().busy()); }

    private static boolean waiting(ApiEntry a) { return a.jobs().stream().anyMatch(j -> j.state() == JobState.WAITING); }

    /** API nay chay scan duoc chua. API khong thuoc nhom nao, hay nhom chay cung luc, thi luon duoc. */
    boolean turn(ApiEntry a) {
        ApiGroup g = of(a);
        if (g == null || g.mode() == ApiGroup.Mode.ALL) return true;
        List<ApiEntry> all = members(g);
        for (ApiEntry m : all) if (m != a && running(m)) return false;
        for (ApiEntry m : all) if (m.id() == g.turn() && scanning(m)) return m == a;
        return all.stream().filter(GroupBook::waiting).findFirst().orElse(a) == a;
    }

    private static boolean running(ApiEntry a) { return a.jobs().stream().anyMatch(j -> j.state() == JobState.RUNNING); }

    /** API nay vua nhan luot. */
    void took(ApiEntry a) {
        ApiGroup g = of(a);
        if (g != null) g.turn(a.id());
    }

    /** API phai xong truoc API nay, null neu API nay khong phai cho ai trong nhom. */
    ApiEntry waitsFor(ApiEntry a) {
        if (!waiting(a) || running(a) || turn(a)) return null;
        List<ApiEntry> all = members(of(a));
        for (int i = all.indexOf(a) - 1; i >= 0; i--) if (scanning(all.get(i))) return all.get(i);
        // bi keo len truoc API dang chay do
        return all.stream().filter(m -> m != a && scanning(m)).findFirst().orElse(null);
    }

    /** Nhom nao khong con scan nao cho thi coi nhu chay xong, lan sau lai bat dau tu API dau tien. */
    void settle() {
        for (ApiGroup g : groups) {
            if (members(g).stream().anyMatch(GroupBook::scanning)) continue;
            g.going(false);
            g.turn(0);
        }
    }
}
