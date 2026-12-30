package com.trntd.param0w0le.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.burpsuite.BurpSuite;
import burp.api.montoya.core.BurpSuiteEdition;
import burp.api.montoya.core.Registration;
import burp.api.montoya.core.Version;
import burp.api.montoya.extension.Extension;
import burp.api.montoya.extension.ExtensionUnloadingHandler;
import burp.api.montoya.http.Http;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.logging.Logging;
import burp.api.montoya.organizer.Organizer;
import burp.api.montoya.persistence.Persistence;
import burp.api.montoya.persistence.Preferences;
import burp.api.montoya.scanner.audit.issues.AuditIssue;
import burp.api.montoya.sitemap.SiteMap;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.hotkey.HotKeyHandler;
import com.trntd.param0w0le.net.Transport;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Burp gia: ghi lai nhung gi extension dang ky, va tra loi request bang trang web gia. */
final class FakeBurp {

    /** Dung chung cho moi project, nen test co the dua cung mot map cho hai Burp. */
    Map<String, String> preferences = new ConcurrentHashMap<>();
    final List<AuditIssue> issues = new CopyOnWriteArrayList<>();
    /** Du lieu cua extension trong file project, giu lai duoc qua nhieu lan nap. */
    FakeProject project = new FakeProject();
    final List<Object> organizer = new CopyOnWriteArrayList<>();
    final List<Object> shown = new CopyOnWriteArrayList<>();
    final List<String> errors = new CopyOnWriteArrayList<>();
    final List<ExtensionUnloadingHandler> unload = new CopyOnWriteArrayList<>();
    /** Phim dang dang ky va viec cua no. */
    final Map<String, HotKeyHandler> hotkeys = new ConcurrentHashMap<>();
    /** Phim extension khac dang giu, dang ky vao la Burp bao loi. */
    final Set<String> taken = ConcurrentHashMap.newKeySet();
    final List<HttpRequestResponse> siteMap = new CopyOnWriteArrayList<>();
    volatile String projectOptions = "{\"project_options\":{\"dns\":{\"hostname_resolution\":[]}}}";
    volatile Component tab;
    volatile HttpHandler traffic;
    volatile ContextMenuItemsProvider menu;
    private final Transport site;
    private final boolean pro;

    FakeBurp(Transport site, boolean pro) {
        this.site = site;
        this.pro = pro;
        FakeMontoya.install();
    }

    private Object answer(Object request) {
        HttpRequest r = (HttpRequest) request;
        var x = site.send(Messages.req(r), false);
        return FakeMontoya.pair(r, x.resp().ok() ? FakeMontoya.response(x.resp().bytes()) : null);
    }

    MontoyaApi api() {
        Version version = Stub.of(Version.class).give("edition", pro ? BurpSuiteEdition.PROFESSIONAL : BurpSuiteEdition.COMMUNITY_EDITION).make();
        BurpSuite suite = Stub.of(BurpSuite.class).give("version", version).on("exportProjectOptionsAsJson", a -> projectOptions)
                .on("importProjectOptionsFromJson", a -> projectOptions = (String) a[0]).make();
        Http http = Stub.of(Http.class).on("sendRequest", a -> answer(a[0]))
                .on("sendRequests", a -> ((List<?>) a[0]).stream().map(this::answer).toList())
                .on("registerHttpHandler", a -> {
                    traffic = (HttpHandler) a[0];
                    return null;
                }).make();
        UserInterface ui = Stub.of(UserInterface.class).give("currentEditorFont", new Font("Monospaced", Font.PLAIN, 12))
                .on("createHttpRequestEditor", x -> Stub.of(HttpRequestEditor.class).give("uiComponent", new JPanel()).on("setRequest", r -> shown.add(r[0])).make())
                .on("createHttpResponseEditor", x -> Stub.of(HttpResponseEditor.class).give("uiComponent", new JPanel()).on("setResponse", r -> shown.add(r[0])).make())
                .on("registerSuiteTab", a -> {
                    tab = (Component) a[1];
                    return null;
                })
                .on("registerContextMenuItemsProvider", a -> {
                    menu = (ContextMenuItemsProvider) a[0];
                    return null;
                })
                .on("registerHotKeyHandler", a -> {
                    String keys = (String) a[1];
                    if (taken.contains(keys) || hotkeys.putIfAbsent(keys, (HotKeyHandler) a[2]) != null) throw new IllegalArgumentException("Hotkey in use");
                    return Stub.of(Registration.class).on("isRegistered", x -> hotkeys.get(keys) == a[2]).on("deregister", x -> hotkeys.remove(keys)).make();
                }).make();
        Preferences prefs = Stub.of(Preferences.class).on("getString", a -> preferences.get(a[0]))
                .on("setString", a -> preferences.put((String) a[0], (String) a[1])).on("deleteString", a -> preferences.remove(a[0])).make();
        return Stub.of(MontoyaApi.class).give("burpSuite", suite).give("http", http).give("userInterface", ui)
                .give("persistence", Stub.of(Persistence.class).give("preferences", prefs).give("extensionData", project.data()).make())
                .give("siteMap", Stub.of(SiteMap.class).on("add", a -> issues.add((AuditIssue) a[0]))
                        .on("requestResponses", a -> List.copyOf(siteMap)).on("issues", a -> List.copyOf(issues)).make())
                .give("organizer", Stub.of(Organizer.class).on("sendToOrganizer", a -> organizer.add(a[0])).make())
                .give("logging", Stub.of(Logging.class).on("logToError", a -> errors.add(String.valueOf(a[0]))).make())
                .give("extension", Stub.of(Extension.class).on("registerUnloadingHandler", a -> unload.add((ExtensionUnloadingHandler) a[0])).make())
                .make();
    }
}
