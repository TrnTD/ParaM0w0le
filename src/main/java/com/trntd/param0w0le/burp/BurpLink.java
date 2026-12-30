package com.trntd.param0w0le.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.ui.Theme;
import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.save.ProjectSave;
import com.trntd.param0w0le.settings.SettingsHome;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.BurpActions;
import com.trntd.param0w0le.ui.ExchangeViewer;
import com.trntd.param0w0le.ui.RequestEditor;

import java.awt.Component;
import java.awt.Font;
import java.util.List;

/** Noi engine voi Burp. Moi lop khac trong package nay deu duoc tao o day. */
public final class BurpLink implements BurpActions {

    private final MontoyaApi api;
    private final Unpacker unpacker;
    private final ScanEngine engine;
    private final TrafficWatcher traffic;
    private final SettingsHome home;
    private final ProjectSave project;
    private final Launcher launcher;

    public BurpLink(MontoyaApi api, SettingsStore settings, EventLog log) {
        this.api = api;
        this.unpacker = new Unpacker(api.utilities().compressionUtils());
        log.mirrorTo(e -> {
            if (e.level() == LogLevel.ERROR) api.logging().logToError(e.api() + ": " + e.text());
            else if (e.level() == LogLevel.FOUND) api.logging().logToOutput(e.api() + ": " + e.text());
        });
        home = new SettingsHome(settings, SettingsSlots.values(api), SettingsSlots.file(api), SettingsSlots.old(api), log);
        settings.home(home);
        home.open();
        settings.hotkeys().remember(settings, SettingsSlots.hotkeys(api));
        engine = new ScanEngine(settings, new BurpTransport(api.http(), unpacker, m -> log.add(LogLevel.DEBUG, 0, "Network", m, 0)),
                new BurpEnvironment(api), log);
        IssueReporter issues = new IssueReporter(api, settings, engine::api);
        engine.onFinding(f -> {
            try {
                issues.report(f);
            } catch (RuntimeException e) {
                log.error("Couldn't add the find to Burp: " + e.getMessage());
            }
        });
        project = new ProjectSave(engine, settings, new ProjectVault(api.persistence().extensionData(), unpacker), log);
        try {
            project.load();
        } catch (RuntimeException e) {
            log.error("Couldn't read what was saved in this project: " + e.getMessage());
        }
        project.start();
        launcher = new Launcher(engine, unpacker);
        traffic = new TrafficWatcher(settings, launcher, engine.memory(), unpacker);
        api.http().registerHttpHandler(traffic);
        GroupPicks groups = new GroupPicks(launcher, this::window);
        api.userInterface().registerContextMenuItemsProvider(new ScanMenu(settings, launcher, new HostOverride(api.burpSuite(), log), groups));
        new Hotkeys(api.userInterface(), settings, launcher, groups, log);
    }

    public ScanEngine engine() { return engine; }

    public void close() {
        traffic.close();
        launcher.close();
        // luu truoc khi dung, de scan dang chay duoc ghi la chua xong chu khong phai da bi dung
        project.close();
        home.close();
        engine.close();
    }

    @Override
    public void toRepeater(Exchange e, String tabName) { api.repeater().sendToRepeater(Messages.toBurp(e).request(), tabName); }

    @Override
    public void toIntruder(Exchange e) { api.intruder().sendToIntruder(Messages.toBurp(e).request()); }

    @Override
    public void toOrganizer(Exchange e) { api.organizer().sendToOrganizer(Messages.toBurp(e)); }

    @Override
    public ExchangeViewer viewer() { return new BurpViewer(api.userInterface(), unpacker); }

    @Override
    public RequestEditor editor() { return new BurpEditor(api.userInterface()); }

    @Override
    public List<Seen> siteMap() {
        return api.siteMap().requestResponses().stream()
                .filter(x -> x.request() != null && x.request().httpService() != null && x.hasResponse())
                .map(x -> new Seen(x.request().method(), Messages.service(x.request().httpService()).origin(),
                        x.request().pathWithoutQuery(), x.request().isInScope(), () -> Messages.exchange(x, unpacker)))
                .toList();
    }

    @Override
    public boolean dark() { return api.userInterface().currentTheme() == Theme.DARK; }

    @Override
    public Font codeFont() { return api.userInterface().currentEditorFont(); }

    @Override
    public Component window() { return api.userInterface().swingUtils().suiteFrame(); }
}
