package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Xep API thanh nhom va chay ca nhom. API vao nhom dang chay thi tu xep hang,
 * API ra khoi nhom dang chay thi dung lai. Nhom chua chay thi khong gui gi.
 */
public final class Groups {

    private final ScanEngine engine;
    private final GroupBook book;

    Groups(ScanEngine engine, GroupBook book) {
        this.engine = engine;
        this.book = book;
    }

    /** Moi nhom, ke ca nhom chua co API nao. Nhom chi mat khi nguoi dung bo no. */
    public List<ApiGroup> all() {
        synchronized (engine) {
            return List.copyOf(book.all());
        }
    }

    /** Cac nhom dung duoc cho API cua host nay, ke ca moi nhom trong vi chung chua thuoc host nao. */
    public List<ApiGroup> on(String host) {
        synchronized (engine) {
            return book.all().stream().filter(g -> g.host().equals(host) || book.members(g).isEmpty()).toList();
        }
    }

    public ApiGroup of(ApiEntry a) {
        synchronized (engine) {
            return book.of(a);
        }
    }

    public List<ApiEntry> members(ApiGroup g) {
        synchronized (engine) {
            return book.members(g);
        }
    }

    /** API phai xong truoc API nay, null neu khong phai cho ai. */
    public ApiEntry waitsFor(ApiEntry a) {
        synchronized (engine) {
            return book.waitsFor(a);
        }
    }

    /** Ten chua ai dung tren host nay: Group 1, Group 2... */
    public String freeName(String host) {
        List<String> used = on(host).stream().map(ApiGroup::name).toList();
        int n = 1;
        while (used.contains("Group " + n)) n++;
        return "Group " + n;
    }

    public ApiGroup create(String host, String name, List<ApiEntry> which) {
        ApiGroup g = new ApiGroup(host, name);
        put(g, which, null);
        return g;
    }

    /** Chuyen cac API vao nhom, ngay truoc API before, hoac cuoi nhom neu before = null. API khac host voi nhom thi bo qua. */
    public void put(ApiGroup g, List<ApiEntry> which, ApiEntry before) {
        synchronized (engine) {
            boolean free = !which.isEmpty() && book.members(g).isEmpty();
            String host = free ? which.get(0).req().service().origin() : g.host();
            List<ApiEntry> same = which.stream().filter(a -> a.req().service().origin().equals(host)).toList();
            change(same, () -> {
                if (!host.equals(g.host())) {
                    // quen API da xoa cua host cu, khong thi hoan tac viec xoa se dua no vao nhom cua host khac
                    g.ids(List.of());
                    g.host(host);
                }
                book.put(g, same, before);
            });
        }
    }

    public void leave(List<ApiEntry> which) { change(which, () -> book.leave(which)); }

    /** Dat nhom nay truoc nhom before, hoac cuoi cung neu before = null. */
    public void move(ApiGroup g, ApiGroup before) {
        synchronized (engine) {
            if (g == before) return;
            List<ApiGroup> all = book.all();
            all.remove(g);
            all.add(before == null ? all.size() : all.indexOf(before), g);
        }
    }

    /** Bo nhom, giu cac API. */
    public void drop(ApiGroup g) {
        List<ApiEntry> was = members(g);
        change(was, () -> book.all().remove(g));
        // Undo dua nhom ve thi nhom nam yen, khong tu gui request
        g.going(false);
    }

    /** Cat nhom khoi danh sach ma khong dung toi API nao. Tra ve viec dat no lai cho cu, de hoan tac. */
    public Runnable cut(ApiGroup g) {
        synchronized (engine) {
            int at = book.all().indexOf(g);
            book.all().remove(g);
            return () -> {
                synchronized (engine) {
                    if (at >= 0 && !book.all().contains(g)) book.all().add(Math.min(at, book.all().size()), g);
                }
            };
        }
    }

    /**
     * Them request vao danh sach roi dat vao nhom, dung thu tu dua vao. API da co san thi chuyen vao nhom chu khong them ban thu hai.
     * Go ten nhom moi trung ten nhom dang co thi vao luon nhom do, khong tao hai nhom cung ten.
     * run = false: cho nguoi dung bam Start, tru khi nhom dang chay.
     */
    public AddResult add(List<Exchange> requests, Collection<ScanKind> kinds, boolean run, Into into) {
        synchronized (engine) {
            AddResult r = engine.add(requests, kinds, run && !into.anywhere());
            if (!into.anywhere()) return r;
            Set<ApiEntry> all = new LinkedHashSet<>(requests.stream().map(engine::similar).filter(Objects::nonNull).toList());
            all.addAll(r.added());
            Map<String, List<ApiEntry>> hosts = new LinkedHashMap<>();
            for (ApiEntry a : all) hosts.computeIfAbsent(a.req().service().origin(), k -> new ArrayList<>()).add(a);
            hosts.forEach((host, l) -> {
                ApiGroup to = into.group() != null ? into.group() : named(host, into.name().strip());
                // API da o san trong nhom thi giu nguyen thu tu
                if (to != null) put(to, l.stream().filter(a -> !to.has(a)).toList(), null);
                else create(host, into.name().isBlank() ? freeName(host) : into.name().strip(), l);
            });
            if (run) engine.plan().start(r.added());
            return r;
        }
    }

    /** Nhom ten nay ma API cua host nay vao duoc, null neu khong co. Nhom da co API duoc chon truoc nhom trong. */
    private ApiGroup named(String host, String name) {
        List<ApiGroup> same = on(host).stream().filter(g -> !name.isEmpty() && g.name().equalsIgnoreCase(name)).toList();
        return same.stream().filter(g -> !book.members(g).isEmpty()).findFirst().orElse(same.isEmpty() ? null : same.get(0));
    }

    /** Lam mot viec doi thanh vien roi cho cac API doi nhom chay hay dung theo nhom moi. */
    void change(Collection<ApiEntry> which, Runnable todo) {
        synchronized (engine) {
            List<ApiGroup> before = new ArrayList<>();
            for (ApiEntry a : which) before.add(book.of(a));
            todo.run();
            int i = 0;
            boolean more = false;
            for (ApiEntry a : which) {
                ApiGroup was = before.get(i++);
                ApiGroup now = book.of(a);
                if (now == was) continue;
                if (now != null && now.going()) {
                    ready(a);
                    more = true;
                } else if (was != null && was.going()) {
                    engine.stop(a);
                }
            }
            engine.nudge();
            if (more) engine.wake();
        }
    }

    private void ready(ApiEntry a) {
        ScanPlan.broken(a).forEach(j -> a.put(engine.again(a, j.kind())));
        ScanPlan.ready(a).forEach(j -> j.state(JobState.WAITING));
        ApiBook.askFirst(a);
    }

    /** Chay moi scan chua xong. Nhom da xong het thi chay lai tu dau. */
    public void start(ApiGroup g) {
        synchronized (engine) {
            List<ApiEntry> all = book.members(g);
            if (all.stream().allMatch(a -> a.jobs().stream().allMatch(j -> j.state() == JobState.DONE || j.state() == JobState.SKIPPED))) {
                all.forEach(a -> List.copyOf(a.jobs()).forEach(j -> a.put(engine.again(a, j.kind()))));
            }
            for (ApiEntry a : all) {
                ready(a);
                if (a.holdReason().isEmpty() && a.paused()) a.paused(false);
            }
            g.going(all.stream().anyMatch(GroupBook::scanning));
            engine.nudge();
            engine.wake();
        }
    }

    /** Dung tai cho, bam Resume thi chay tiep dung cho do. */
    public void pause(ApiGroup g) { for (ApiEntry a : members(g)) if (a.active() && a.holdReason().isEmpty()) engine.pause(a, true); }

    /** Chay tiep ca nhung API dang cho nguoi dung dong y. */
    public void resume(ApiGroup g) {
        synchronized (engine) {
            g.going(true);
            for (ApiEntry a : book.members(g)) if (a.paused()) engine.pause(a, false);
        }
    }

    /** Thoi han. Scan chua chay thi ve lai trang thai chua bat dau. */
    public void stop(ApiGroup g) {
        synchronized (engine) {
            g.going(false);
            book.members(g).stream().filter(ApiEntry::active).forEach(engine::stop);
        }
    }

    public void mode(ApiGroup g, ApiGroup.Mode m) {
        synchronized (engine) {
            g.mode(m);
            engine.nudge();
        }
    }

    /** Nap lai cac nhom da luu, goi mot lan luc khoi dong. */
    public void load(List<ApiGroup> saved) {
        synchronized (engine) {
            book.all().addAll(saved);
        }
    }

    /** Nho cach xep nhom luc nay, de hoan tac. */
    public GroupsBefore before() {
        synchronized (engine) {
            return new GroupsBefore(engine, book);
        }
    }
}
