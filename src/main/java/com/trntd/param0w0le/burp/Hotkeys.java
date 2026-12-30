package com.trntd.param0w0le.burp;

import burp.api.montoya.core.Registration;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.hotkey.HotKeyContext;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Hotkey;
import com.trntd.param0w0le.settings.SettingsStore;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Phim tat trong khung request cua Burp. Nguoi dung doi hay tat phim nao thi tra phim do lai cho Burp ngay. */
final class Hotkeys {

    private record Bound(String keys, Registration at) { }

    private final UserInterface ui;
    private final SettingsStore settings;
    private final Launcher launcher;
    private final GroupPicks groups;
    private final EventLog log;
    private final Map<Hotkey, Bound> bound = new EnumMap<>(Hotkey.class);

    Hotkeys(UserInterface ui, SettingsStore settings, Launcher launcher, GroupPicks groups, EventLog log) {
        this.ui = ui;
        this.settings = settings;
        this.launcher = launcher;
        this.groups = groups;
        this.log = log;
        apply();
        settings.onChange(this::apply);
    }

    /** Bo het phim cu truoc roi moi dang ky phim moi, vi hai viec co the vua doi phim cho nhau. */
    private synchronized void apply() {
        Map<String, Hotkey> owner = new HashMap<>();
        for (Hotkey h : Hotkey.values()) if (h.keys(settings) != null) owner.putIfAbsent(h.keys(settings), h);
        for (Hotkey h : Hotkey.values()) {
            Bound b = bound.get(h);
            if (b == null || b.keys.equals(h.keys(settings)) && owner.get(b.keys) == h) continue;
            b.at.deregister();
            bound.remove(h);
        }
        for (Hotkey h : Hotkey.values()) {
            String keys = h.keys(settings);
            String problem = "";
            if (keys == null) problem = "These keys can't be used. Click the box and press others.";
            else if (!keys.isEmpty() && owner.get(keys) != h) problem = keys + " is already used for " + owner.get(keys).label + ".";
            else if (!keys.isEmpty() && !works(h, keys)) problem = "Burp didn't accept " + keys + ". Something else may be using it. Pick other keys.";
            if (!problem.isEmpty() && settings.hotkeys().problem(h.key).isEmpty()) log.warn("The hotkey for " + h.label + " doesn't work. " + problem);
            settings.hotkeys().problem(h, problem);
        }
    }

    /** Phim chua dang ky thi dang ky luon. Lan truoc bi tu choi thi thu lai, vi extension kia co the da tat. */
    private boolean works(Hotkey h, String keys) {
        if (bound.containsKey(h)) return bound.get(h).at.isRegistered();
        try {
            Registration at = ui.registerHotKeyHandler(HotKeyContext.HTTP_MESSAGE_EDITOR, keys, e -> e.messageEditorRequestResponse().ifPresent(m -> run(h, m.requestResponse())));
            bound.put(h, new Bound(keys, at));
            return at.isRegistered();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void run(Hotkey h, HttpRequestResponse x) {
        switch (h) {
            case USUAL -> launcher.later(List.of(x), settings.usualScans());
            case QUERY -> launcher.later(List.of(x), List.of(ScanKind.QUERY));
            case HEADER -> launcher.later(List.of(x), List.of(ScanKind.HEADER));
            case COOKIE -> launcher.later(List.of(x), List.of(ScanKind.COOKIE));
            case BODY -> launcher.later(List.of(x), List.of(ScanKind.BODY));
            case GROUP -> groups.quick(x);
        }
    }
}
