package com.trntd.param0w0le.burp;

import burp.api.montoya.core.ToolSource;
import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import com.trntd.param0w0le.ParaM0w0leExtension;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import javax.swing.JMenu;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nap ca extension vao Burp gia. Khong thay duoc viec thu trong Burp that, nhung bat duoc loi noi day. */
class ExtensionTest {

    private final FakeSite site = DemoSite.site();
    private FakeBurp burp;

    private void load(boolean pro, String... settings) throws Exception {
        burp = new FakeBurp(site, pro);
        java.nio.file.Path words = java.nio.file.Files.createTempFile("words", ".txt");
        words.toFile().deleteOnExit();
        java.nio.file.Files.write(words, List.of("debug", "x-forwarded-host", "page"));
        StringBuilder sb = new StringBuilder("{\"shared\":{\"max requests per second\":\"0\",\"use basic wordlist\":\"false\",\"use custom wordlist\":\"true\","
                + "\"custom wordlist path\":\"" + words.toString().replace("\\", "\\\\") + "\"");
        for (int i = 0; i < settings.length; i += 2) sb.append(",\"").append(settings[i]).append("\":\"").append(settings[i + 1]).append('"');
        burp.project.strings.put("settings", sb.append("}}").toString());
        new ParaM0w0leExtension().initialize(burp.api());
        SwingUtilities.invokeAndWait(() -> { });
    }

    @AfterEach
    void unload() { if (burp != null) burp.unload.forEach(h -> h.extensionUnloaded()); }

    private static void until(BooleanSupplier done, String what) throws InterruptedException {
        for (int i = 0; i < 2_000 && !done.getAsBoolean(); i++) Thread.sleep(10);
        assertTrue(done.getAsBoolean(), what);
    }

    private static HttpRequest request(Req r) { return Messages.toBurp(r); }

    private void click(Req r, String... path) {
        HttpRequestResponse x = FakeMontoya.pair(request(r), FakeMontoya.response(site.send(r, false).resp().bytes()));
        List<Component> items = burp.menu.provideMenuItems(Stub.of(ContextMenuEvent.class).give("selectedRequestResponses", List.of(x)).make());
        for (Component c : items) {
            if (!((AbstractButton) c).getText().equals(path[0])) continue;
            if (path.length == 1) {
                ((AbstractButton) c).doClick(0);
                return;
            }
            for (Component d : ((JMenu) c).getMenuComponents()) {
                if (((AbstractButton) d).getText().equals(path[1])) {
                    ((AbstractButton) d).doClick(0);
                    return;
                }
            }
        }
        throw new AssertionError("No menu item " + String.join(" > ", path));
    }

    private static HttpRequestToBeSent sent(Req r, ToolType tool) {
        return FakeMontoya.fill(Stub.of(HttpRequestToBeSent.class), Messages.service(r.service()), r.bytes()).give("toolSource", from(tool)).make();
    }

    private static ToolSource from(ToolType tool) {
        return Stub.of(ToolSource.class).give("toolType", tool).on("isFromTool", a -> List.of((ToolType[]) a[0]).contains(tool)).make();
    }

    @Test
    void loadsTheTabAndReportsAFindToBurp() throws Exception {
        load(true);
        assertNotNull(burp.tab);
        assertEquals(6, burp.hotkeys.size());
        click(Lab.get("/v2/orders?page=1"), "Guess hidden inputs", "Headers");
        until(() -> !burp.issues.isEmpty(), "issue added to the site map, errors: " + burp.errors);
        assertTrue(burp.issues.get(0).name().startsWith("ParaM0w0le: "), burp.issues.get(0).name());
        assertTrue(burp.issues.get(0).detail().contains("x-forwarded-host"));
        assertEquals("https://www.shop.test/v2/orders?page=1", burp.issues.get(0).baseUrl());
        assertTrue(burp.organizer.isEmpty());
        assertEquals(List.of(), burp.errors);
    }

    @Test
    void pickingAScanOnAKnownApiAddsItThere() throws Exception {
        load(true);
        click(Lab.get("/v2/orders?page=1"), "Guess hidden inputs", "Cookies");
        click(Lab.get("/v2/orders?page=2"), "Guess hidden inputs", "Query params");
        until(() -> burp.issues.stream().anyMatch(i -> i.detail().contains("debug")), "scan ran on the API already in the list, errors: " + burp.errors);
        assertEquals("https://www.shop.test/v2/orders?page=1", burp.issues.get(0).baseUrl());
    }

    @Test
    void addToGroupFromProxyOrRepeaterWaitsForStart() throws Exception {
        load(true);
        ScanEngine engine = new Lab(site).engine;
        Launcher launcher = new Launcher(engine, new Unpacker(Stub.of(burp.api.montoya.utilities.CompressionUtils.class).make()));
        GroupPicks picks = new GroupPicks(launcher, () -> null, first -> "Login");
        HttpRequestResponse a = pair(Lab.get("/v2/cart"));
        HttpRequestResponse b = pair(Lab.get("/v2/users/me"));
        assertNull(picks.again(List.of(a)), "never added to a group yet");
        ((AbstractButton) picks.menu(List.of(a)).getMenuComponent(0)).doClick(0);
        until(() -> engine.groups().all().size() == 1, "group made");
        ((AbstractButton) picks.menu(List.of(b, a)).getMenuComponent(0)).doClick(0);
        until(() -> engine.apis().size() == 2, "second API added");
        ApiGroup g = engine.groups().all().get(0);
        until(() -> engine.groups().members(g).size() == 2, "both in the group");
        assertEquals("Login  (2 APIs)", ((AbstractButton) picks.menu(List.of(a)).getMenuComponent(0)).getText());
        assertEquals("/v2/cart", engine.groups().members(g).get(0).req().path());
        assertTrue(engine.apis().stream().allMatch(x -> x.jobs().isEmpty()), "no scan is chosen for you");
        // "New group..." ma go trung ten nhom dang co, khac hoa thuong cung vay, thi vao nhom do
        GroupPicks loud = new GroupPicks(launcher, () -> null, first -> " LOGIN ");
        JMenu menu = loud.menu(List.of(pair(Lab.get("/v2/coupons"))));
        AbstractButton fresh = (AbstractButton) menu.getMenuComponent(menu.getMenuComponentCount() - 1);
        assertEquals("New group...", fresh.getText());
        fresh.doClick(0);
        until(() -> engine.groups().members(g).size() == 3, "joined the group with that name");
        assertEquals(List.of(g), engine.groups().all());
        engine.remove(List.of(engine.groups().members(g).get(2)));
        assertTrue(!engine.running());
        until(() -> picks.again(List.of(a)) != null, "one click for the group used last");
        assertEquals("Add to Login", picks.again(List.of(a)).getText());
        ApiGroup planned = engine.groups().create(g.host(), "Orders", List.of());
        HttpRequestResponse c = pair(Lab.get("/v2/search?q=1"));
        assertEquals(List.of(g, planned), launcher.recent(g.host()));
        launcher.group(List.of(c), Into.group(planned));
        until(() -> engine.groups().members(planned).size() == 1, "added to a group that was empty");
        until(() -> launcher.last(g.host()) == planned, "now the one used last");
        assertEquals(List.of(planned, g), launcher.recent(g.host()));
        assertTrue(!engine.running());
        engine.pause();
        launcher.scan(List.of(pair(Lab.get("/v2/other"))), List.of(ScanKind.QUERY));
        assertTrue(engine.paused() && !engine.running(), "adding doesn't undo Pause all");
        launcher.close();
        engine.close();
    }

    /** Nhom dat san khi chua co API nao phai chon duoc tu bat ky request nao. */
    @Test
    void groupsMadeBeforeAnyApiAreOfferedOnEveryRequest() throws Exception {
        load(true);
        ScanEngine engine = new Lab(site).engine;
        Launcher launcher = new Launcher(engine, new Unpacker(Stub.of(burp.api.montoya.utilities.CompressionUtils.class).make()));
        GroupPicks picks = new GroupPicks(launcher, () -> null, first -> "unused");
        ApiGroup login = engine.groups().create("", "Login", List.of());
        HttpRequestResponse a = pair(Lab.get("/v2/cart"));
        AbstractButton b = (AbstractButton) picks.menu(List.of(a)).getMenuComponent(0);
        assertEquals("Login  (0 APIs)", b.getText());
        assertEquals(List.of(login), launcher.recent("https://anything.test"));
        b.doClick(0);
        until(() -> engine.groups().members(login).size() == 1, "added");
        assertEquals(List.of(login), engine.groups().all());
        assertEquals(engine.apis().get(0).req().service().origin(), login.host());
        assertEquals(List.of(), launcher.recent("https://anything.test"));
        launcher.close();
        engine.close();
    }

    private HttpRequestResponse pair(Req r) { return FakeMontoya.pair(request(r), FakeMontoya.response(site.send(r, false).resp().bytes())); }

    @Test
    void communityEditionGetsFindsInOrganizer() throws Exception {
        load(false);
        click(Lab.get("/v2/orders?page=1"), "Guess hidden inputs", "Query params");
        until(() -> !burp.organizer.isEmpty(), "find sent to Organizer, errors: " + burp.errors);
        assertTrue(burp.issues.isEmpty());
    }

    @Test
    void cacheBusterIsAddedToOtherToolsOnly() throws Exception {
        load(true, "Add dynamic cachebuster", "true");
        Req r = Lab.get("/v2/orders?page=1");
        assertNotEquals(r.text(), Messages.req(burp.traffic.handleHttpRequestToBeSent(sent(r, ToolType.REPEATER)).request()).text());
        assertEquals(r.text(), Messages.req(burp.traffic.handleHttpRequestToBeSent(sent(r, ToolType.EXTENSIONS)).request()).text());
    }

    @Test
    void randomPlaceholderIsFilledIn() throws Exception {
        load(true);
        Req r = Lab.post("/a?x=$randomplz", "text/plain", "id=$randomplz");
        Req out = Messages.req(burp.traffic.handleHttpRequestToBeSent(sent(r, ToolType.REPEATER)).request());
        assertTrue(!out.text().contains("$randomplz"));
        assertEquals(String.valueOf(out.body().length()), out.header("Content-Length"));
    }

    @Test
    void inScopeProxyTrafficIsScannedWhenAsked() throws Exception {
        load(true, "enable auto-mine", "true", "auto-mine params", "true");
        Req r = Lab.get("/v2/search?q=1");
        HttpResponseReceived ok = Stub.of(HttpResponseReceived.class).give("toolSource", from(ToolType.PROXY))
                .give("initiatingRequest", FakeMontoya.requestStub(Messages.service(r.service()), r.bytes()).give("isInScope", true)
                        .give("copyToTempFile", request(r)).make())
                .give("copyToTempFile", FakeMontoya.response(site.send(r, false).resp().bytes())).make();
        burp.traffic.handleHttpResponseReceived(ok);
        until(() -> burp.issues.stream().anyMatch(i -> i.detail().contains("debug")), "auto-mined param reported, errors: " + burp.errors);
    }

    @Test
    void hostThatDiffersFromTheTargetCanBeRouted() throws Exception {
        load(true);
        Req r = Lab.get("/").withService(new com.trntd.param0w0le.net.Service("127.0.0.1", 443, true)).withHeader("Host", "admin.shop.test");
        click(r, "Send admin.shop.test through 127.0.0.1");
        until(() -> burp.projectOptions.contains("ip_address"), "hostname override saved");
        assertEquals("{\"project_options\":{\"dns\":{\"hostname_resolution\":[{\"enabled\":true,\"hostname\":\"admin.shop.test\",\"ip_address\":\"127.0.0.1\"}]}}}",
                burp.projectOptions);
    }

    @Test
    void pseudoHeadersBecomeAnHttp2Request() {
        FakeMontoya.install();
        String sent = new String(request(Lab.get("/a?b=1").withRawLine(":scheme: http")).toByteArray().getBytes());
        assertTrue(sent.contains("h2-:scheme: http\r\n"), sent);
        assertTrue(sent.contains("h2-:path: /a?b=1\r\n"), sent);
        assertTrue(sent.contains("h2-:authority: www.shop.test\r\n"), sent);
        assertTrue(sent.contains("h2-user-agent: test\r\n"), sent);
    }
}
