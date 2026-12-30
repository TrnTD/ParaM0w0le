package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Removed;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.NoteDialog;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.function.Supplier;

/** Viec lam duoc voi mot hay nhieu API, ngoai chuyen scan. Chuyen scan nam o Setup. */
public final class ApiActions {

    /** Mo qua nhieu tab Repeater thi phai don tay, nen hoi truoc. */
    private static final int MANY_TABS = 10;

    /** Hoi truoc khi lam viec khong the hoan tac. Test thay bang cau tra loi co san. */
    public interface Ask {

        boolean ok(String question);

        static Ask dialog(JComponent near) {
            return q -> JOptionPane.showConfirmDialog(near, q, "ParaM0w0le", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
        }
    }

    private final UiState state;
    private final JComponent near;
    private final Ask ask;
    /** Request dang xem cua mot API. Mot API thi gui cai dang xem, nhieu API thi gui request goc cua tung cai. */
    private Function<ApiEntry, Exchange> seen = ApiEntry::base;

    public ApiActions(UiState state, JComponent near) { this(state, near, Ask.dialog(near)); }

    ApiActions(UiState state, JComponent near, Ask ask) {
        this.state = state;
        this.near = near;
        this.ask = ask;
    }

    public static String name(List<ApiEntry> l) { return l.size() == 1 ? Text.cut(l.get(0).label(), 60) : Text.plural(l.size(), "API"); }

    /** Dang cho nguoi dung dong y moi chay tiep. */
    public static boolean held(ApiEntry a) { return !a.holdReason().isEmpty() && a.active(); }

    /** shown: thu tu dang hien, de biet mo API nao sau khi xoa. */
    public void remove(List<ApiEntry> which, List<ApiEntry> shown) { remove(which, shown, () -> () -> { }); }

    /** also: viec lam them ngay sau khi xoa, tra ve cach hoan tac viec do. */
    void remove(List<ApiEntry> which, List<ApiEntry> shown, Supplier<Runnable> also) {
        if (which.isEmpty()) return;
        ApiEntry open = state.api();
        Finding find = state.finding();
        var ticks = state.ticked.save();
        Removed gone = state.engine.remove(which);
        Runnable back = also.get();
        state.ticked.set(which, false);
        Runnable undo = state.undo.push("Remove " + name(gone.apis()), () -> {
            back.run();
            state.engine.restore(gone);
            state.ticked.restore(ticks);
            if (!gone.apis().contains(open)) state.refresh(); else if (find != null) state.select(find); else state.select(open);
        });
        ApiEntry next = gone.apis().contains(open) ? KeptList.neighbour(shown, open, a -> !gone.apis().contains(a)) : null;
        if (next != null) state.select(next); else state.refresh();
        String finds = gone.findings().isEmpty() ? "" : " and " + Text.plural(gone.findings().size(), "find");
        Toast.undo(near, "Removed " + name(gone.apis()) + finds, () -> {
            undo.run();
            state.refresh();
        });
    }

    public void mark(List<ApiEntry> which, Mark m) {
        Map<ApiEntry, Mark> was = now(which, a -> a.tag().mark());
        which.forEach(a -> a.tag().mark(m));
        state.undo.push("Highlight " + name(which), () -> {
            was.forEach((a, k) -> a.tag().mark(k));
            state.refresh();
        });
        state.refresh();
    }

    public void note(List<ApiEntry> which) {
        if (which.isEmpty()) return;
        String now = which.get(0).tag().note();
        String text = NoteDialog.ask(near, name(which), which.stream().allMatch(a -> a.tag().note().equals(now)) ? now : "");
        if (text == null) return;
        Map<ApiEntry, String> was = now(which, a -> a.tag().note());
        which.forEach(a -> a.tag().note(text));
        state.undo.push("Note on " + name(which), () -> {
            was.forEach((a, n) -> a.tag().note(n));
            state.refresh();
        });
        state.refresh();
    }

    private static <T> Map<ApiEntry, T> now(List<ApiEntry> which, Function<ApiEntry, T> what) { return which.stream().collect(Collectors.toMap(a -> a, what)); }

    public void copyUrls(List<ApiEntry> which) {
        Clip.put(Clip.urls(which));
        Toast.show(near, which.size() == 1 ? "URL copied" : Text.plural(which.size(), "URL") + " copied");
    }

    public void copyRequests(List<ApiEntry> which) {
        Clip.put(Clip.requests(which));
        Toast.show(near, which.size() == 1 ? "Request copied" : Text.plural(which.size(), "request") + " copied");
    }

    void seen(Function<ApiEntry, Exchange> f) { seen = f; }

    private Exchange what(List<ApiEntry> which, ApiEntry a) { return which.size() == 1 ? seen.apply(a) : a.base(); }

    /** " with x-forwarded-host" khi cai vua gui la request cua mot ket qua. */
    private String with(List<ApiEntry> which) {
        Finding f = state.finding();
        return f == null || what(which, which.get(0)) == which.get(0).base() ? "" : " with " + f.name();
    }

    public void toRepeater(List<ApiEntry> which) {
        if (which.size() > MANY_TABS && !ask.ok("This opens " + which.size() + " Repeater tabs. Go on?")) return;
        which.forEach(a -> state.burp.toRepeater(what(which, a), Text.cut(a.label(), 40)));
        Toast.show(near, "Sent to Repeater: " + name(which) + with(which));
    }

    public void toIntruder(List<ApiEntry> which) {
        if (which.size() > MANY_TABS && !ask.ok("This opens " + which.size() + " Intruder tabs. Go on?")) return;
        which.forEach(a -> state.burp.toIntruder(what(which, a)));
        Toast.show(near, "Sent to Intruder: " + name(which) + with(which));
    }
}
