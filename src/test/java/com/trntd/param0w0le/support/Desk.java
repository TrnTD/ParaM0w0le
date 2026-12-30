package com.trntd.param0w0le.support;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.Predicate;

/** Ca giao dien voi trang ban hang gia, de test bam nut va phim nhu nguoi dung. */
public final class Desk implements AutoCloseable {

    public interface Work { void run() throws Exception; }

    public final Lab lab = new Lab(DemoSite.site()).words("debug", "isAdmin", "x-forwarded-host", "limit");
    public final List<ApiEntry> apis;
    public final UiState state = new UiState(lab.engine, lab.settings, DemoSite.burp(false));
    public MainTab tab;

    /** scan = false: moi scan nam cho, khong gui gi. */
    public Desk(boolean scan, ScanKind... kinds) throws Exception {
        apis = lab.engine.add(DemoSite.requests(), List.of(kinds)).added();
        if (scan) {
            lab.engine.start();
            lab.await();
        } else {
            lab.engine.pause();
        }
        ui(() -> tab = new MainTab(state));
    }

    public static void ui(Work w) throws Exception {
        Throwable[] bad = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                w.run();
            } catch (Throwable e) {
                bad[0] = e;
            }
        });
        if (bad[0] instanceof Error e) throw e;
        if (bad[0] != null) throw new AssertionError(bad[0]);
    }

    public static <T extends Component> T find(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            T t = c instanceof Container k ? find(k, type, ok) : null;
            if (t != null) return t;
        }
        return null;
    }

    public static AbstractButton button(Container in, String start) { return find(in, AbstractButton.class, b -> b.getText() != null && b.getText().startsWith(start)); }

    /** Phim tat cua mot bang hay danh sach co RowMenu. */
    public static void key(JComponent on, String key) {
        on.getActionMap().get("row " + key).actionPerformed(new ActionEvent(on, ActionEvent.ACTION_PERFORMED, ""));
    }

    /** Cho toi khi dung, dung cho viec lam o luong khac. */
    public static void until(java.util.function.BooleanSupplier ok) throws Exception {
        boolean[] yes = {false};
        for (int i = 0; i < 500 && !yes[0]; i++) {
            ui(() -> yes[0] = ok.getAsBoolean());
            if (!yes[0]) Thread.sleep(20);
        }
        if (!yes[0]) throw new AssertionError("Waited too long");
    }

    @Override
    public void close() throws Exception {
        ui(tab::close);
        lab.engine.close();
    }
}
