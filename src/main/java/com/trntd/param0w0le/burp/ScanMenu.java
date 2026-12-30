package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.scanner.audit.issues.AuditIssue;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import com.trntd.param0w0le.model.ScanGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Hotkey;
import com.trntd.param0w0le.settings.SettingsStore;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Menu chuot phai trong Proxy, Repeater, Target... */
final class ScanMenu implements ContextMenuItemsProvider {

    private static final Map<ScanKind, Hotkey> HOTKEYS = Map.of(ScanKind.QUERY, Hotkey.QUERY, ScanKind.HEADER, Hotkey.HEADER, ScanKind.COOKIE, Hotkey.COOKIE, ScanKind.BODY, Hotkey.BODY);

    private final SettingsStore settings;
    private final Launcher launcher;
    private final HostOverride override;
    private final GroupPicks groups;

    ScanMenu(SettingsStore settings, Launcher launcher, HostOverride override, GroupPicks groups) {
        this.settings = settings;
        this.launcher = launcher;
        this.override = override;
        this.groups = groups;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        List<HttpRequestResponse> on = selected(event);
        if (on.isEmpty()) return List.of();
        List<Component> out = new ArrayList<>();
        // phim tat chi an trong khung request, nen menu cua bang thi khong ghi phim
        boolean editor = event.messageEditorRequestResponse().isPresent();
        out.add(keys(item("Run the usual scans", on, settings.usualScans()), editor ? Hotkey.USUAL : null));
        JMenuItem again = groups.again(on);
        if (again != null) out.add(again);
        JMenu into = groups.menu(on);
        String key = editor ? working(Hotkey.GROUP) : "";
        // JMenu khong cho gan phim, nen ghi vao ten
        if (!key.isEmpty()) into.setText(into.getText() + "  (" + key + ")");
        out.add(into);
        out.add(item("Guess everything", on, ScanKind.in(ScanGroup.GUESS)));
        for (ScanGroup g : ScanGroup.values()) {
            JMenu m = new JMenu(g.label);
            for (ScanKind k : ScanKind.in(g)) m.add(keys(item(k.label, on, List.of(k)), editor ? HOTKEYS.get(k) : null));
            out.add(m);
        }
        out.add(item("Add to the list without scanning", on, List.of()));
        JMenuItem route = override.menuItem(on.get(0));
        if (route != null) out.add(route);
        return out;
    }

    /** Phim dang dung duoc cua viec nay, rong neu tat hoac dang bi giu. */
    private String working(Hotkey h) {
        String keys = h.keys(settings);
        return keys == null || !settings.hotkeys().problem(h.key).isEmpty() ? "" : keys;
    }

    private JMenuItem keys(JMenuItem i, Hotkey h) {
        String keys = h == null ? "" : working(h);
        if (keys.isEmpty()) return i;
        int plus = keys.lastIndexOf('+');
        i.setAccelerator(KeyStroke.getKeyStroke(keys.substring(0, plus).toLowerCase(Locale.ROOT).replace('+', ' ') + " " + keys.substring(plus + 1)));
        return i;
    }

    private JMenuItem item(String text, List<HttpRequestResponse> on, Collection<ScanKind> kinds) {
        JMenuItem i = new JMenuItem(text);
        // doc va them request co the lau khi chon ca nghin dong, khong lam tren luong giao dien
        i.addActionListener(e -> launcher.later(on, kinds));
        return i;
    }

    private static List<HttpRequestResponse> selected(ContextMenuEvent event) {
        if (event.messageEditorRequestResponse().isPresent()) return List.of(event.messageEditorRequestResponse().get().requestResponse());
        if (!event.selectedRequestResponses().isEmpty()) return event.selectedRequestResponses();
        List<HttpRequestResponse> out = new ArrayList<>();
        for (AuditIssue i : event.selectedIssues()) if (!i.requestResponses().isEmpty()) out.add(i.requestResponses().get(0));
        return out;
    }
}
