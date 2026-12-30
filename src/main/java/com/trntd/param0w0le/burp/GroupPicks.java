package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.ui.add.QuickGroup;
import com.trntd.param0w0le.util.Text;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Dua request vao nhom tu bat ky dau trong Burp: muc bam mot lan, menu con "Add to group", va o chon nhanh cho phim tat. */
final class GroupPicks {

    private final Launcher launcher;
    private final Supplier<Component> window;
    /** Hoi ten nhom. Nhan ten goi y, tra ve null neu nguoi dung bo. */
    private final UnaryOperator<String> askName;

    GroupPicks(Launcher launcher, Supplier<Component> window) {
        this(launcher, window, first -> (String) JOptionPane.showInputDialog(window.get(), "Name of the group", "New group", JOptionPane.PLAIN_MESSAGE, null, null, first));
    }

    GroupPicks(Launcher launcher, Supplier<Component> window, UnaryOperator<String> askName) {
        this.launcher = launcher;
        this.window = window;
        this.askName = askName;
    }

    JMenu menu(List<HttpRequestResponse> on) {
        JMenu m = new JMenu("Add to group");
        List<String> hosts = hosts(on);
        // nhom chi chua API cua mot host, chon nhieu host thi khong biet vao nhom nao
        if (hosts.size() == 1) for (ApiGroup g : launcher.groups().on(hosts.get(0))) m.add(item(g.name() + "  (" + Text.plural(launcher.groups().members(g).size(), "API") + ")", () -> launcher.group(on, Into.group(g))));
        if (m.getItemCount() > 0) m.addSeparator();
        m.add(item(hosts.size() > 1 ? "New group on each host..." : "New group...", () -> {
            String name = askName.apply(hosts.isEmpty() ? "Group 1" : launcher.groups().freeName(hosts.get(0)));
            if (name != null) launcher.group(on, Into.fresh(name));
        }));
        return m;
    }

    private static List<String> hosts(List<HttpRequestResponse> on) {
        return on.stream().filter(x -> x.request() != null && x.request().httpService() != null)
                .map(x -> Messages.service(x.request().httpService()).origin()).distinct().toList();
    }

    /** "Add to Login": nhom vua dung gan nhat, khoi phai mo menu con. Null neu chua them vao nhom nao. */
    JMenuItem again(List<HttpRequestResponse> on) {
        List<String> hosts = hosts(on);
        ApiGroup g = hosts.size() == 1 ? launcher.last(hosts.get(0)) : null;
        return g == null ? null : item("Add to " + g.name(), () -> launcher.group(on, Into.group(g)));
    }

    /** Mo o chon nhanh cho request dang xem. */
    void quick(HttpRequestResponse x) {
        if (hosts(List.of(x)).isEmpty()) return;
        SwingUtilities.invokeLater(() -> QuickGroup.open(window.get(), done -> chooser(x, done)));
    }

    QuickGroup chooser(HttpRequestResponse x, Runnable done) {
        ApiEntry known = launcher.known(x);
        return new QuickGroup(x.request().method() + " " + x.request().url(), launcher.recent(hosts(List.of(x)).get(0)), g -> launcher.groups().members(g).size(),
                known == null ? null : launcher.groups().of(known), into -> launcher.group(List.of(x), into), done);
    }

    private static JMenuItem item(String text, Runnable action) {
        JMenuItem i = new JMenuItem();
        i.putClientProperty("html.disable", Boolean.TRUE);
        i.setText(text);
        i.addActionListener(e -> action.run());
        return i;
    }
}
