package com.trntd.param0w0le.burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.MessageEditorHttpRequestResponse;
import burp.api.montoya.ui.hotkey.HotKeyEvent;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Doi, tat phim tat thi Burp nhan ngay, va moi project dung chung mot bo phim. */
class HotkeysTest {

    private final Map<String, String> shared = new ConcurrentHashMap<>();
    private final List<BurpLink> open = new ArrayList<>();
    private FakeBurp burp;

    private SettingsStore open(String... taken) {
        burp = new FakeBurp(DemoSite.site(), true);
        burp.preferences = shared;
        burp.taken.addAll(List.of(taken));
        SettingsStore s = new SettingsStore();
        open.add(new BurpLink(burp.api(), s, new EventLog()));
        return s;
    }

    @AfterEach
    void close() { open.forEach(BurpLink::close); }

    private static MessageEditorHttpRequestResponse editor() {
        var r = Lab.get("/v2/orders?page=1");
        HttpRequestResponse x = FakeMontoya.pair(Messages.toBurp(r), FakeMontoya.response(DemoSite.site().send(r, false).resp().bytes()));
        return Stub.of(MessageEditorHttpRequestResponse.class).give("requestResponse", x).make();
    }

    @Test
    void aChangedKeyWorksAtOnceAndTheOldOneIsGivenBack() throws Exception {
        SettingsStore s = open();
        assertEquals(Set.of("Ctrl+Alt+M", "Ctrl+Alt+Q", "Ctrl+Alt+H", "Ctrl+Alt+C", "Ctrl+Alt+B", "Ctrl+Alt+G"), burp.hotkeys.keySet());
        s.set(null, "hotkey query", "ctrl + shift + 7");
        s.set(null, "hotkey header", "");
        assertEquals(Set.of("Ctrl+Alt+M", "Ctrl+Shift+7", "Ctrl+Alt+C", "Ctrl+Alt+B", "Ctrl+Alt+G"), burp.hotkeys.keySet());
        burp.hotkeys.get("Ctrl+Shift+7").handle(Stub.of(HotKeyEvent.class).give("messageEditorRequestResponse", Optional.of(editor())).make());
        for (int i = 0; i < 500 && open.get(0).engine().apis().isEmpty(); i++) Thread.sleep(10);
        assertEquals(List.of(ScanKind.QUERY), open.get(0).engine().apis().get(0).kinds());
    }

    @Test
    void twoActionsCanSwapKeys() {
        SettingsStore s = open();
        s.replaceWith("{\"shared\":{\"hotkey query\":\"Ctrl+Alt+H\",\"hotkey header\":\"Ctrl+Alt+Q\"}}");
        assertEquals(6, burp.hotkeys.size());
        assertEquals("", s.hotkeys().problem("hotkey query") + s.hotkeys().problem("hotkey header"));
        // Reset mot ben thi hai viec cung mot phim, chi viec dung truoc duoc giu
        s.reset(null, "hotkey header");
        assertEquals("Ctrl+Alt+H is already used for Query params.", s.hotkeys().problem("hotkey header"));
        assertEquals("", s.hotkeys().problem("hotkey query"));
        assertEquals(5, burp.hotkeys.size());
        s.reset(null, "hotkey query");
        assertEquals("", s.hotkeys().problem("hotkey query") + s.hotkeys().problem("hotkey header"));
        assertEquals(6, burp.hotkeys.size());
    }

    @Test
    void aKeyHeldBySomethingElseIsReportedAndTriedAgain() {
        SettingsStore s = open("Ctrl+Alt+Q");
        assertTrue(s.hotkeys().problem("hotkey query").startsWith("Burp didn't accept Ctrl+Alt+Q."));
        assertEquals(5, burp.hotkeys.size());
        burp.taken.clear();
        s.set(null, "thread pool size", 3);
        assertEquals("", s.hotkeys().problem("hotkey query"));
        assertEquals(6, burp.hotkeys.size());
    }

    @Test
    void everyProjectUsesTheSameKeys() {
        SettingsStore one = open();
        one.set(null, "thread pool size", 3);
        assertTrue(shared.isEmpty(), "only hotkeys are shared: " + shared);
        one.set(null, "hotkey query", "");
        one.set(null, "hotkey body", "Ctrl+Alt+9");
        SettingsStore two = open();
        assertEquals("", two.text("hotkey query"));
        assertEquals("Ctrl+Alt+9", two.text("hotkey body"));
        assertEquals(8, two.number("thread pool size"));
        assertTrue(!burp.hotkeys.containsKey("Ctrl+Alt+Q") && burp.hotkeys.containsKey("Ctrl+Alt+9"));
        two.reset(null, "hotkey query");
        assertEquals("Ctrl+Alt+Q", open().text("hotkey query"));
    }

    private JMenuItem item(ContextMenuEvent e, String... path) {
        List<Component> in = burp.menu.provideMenuItems(e);
        for (int i = 0; ; i++) {
            String name = path[i];
            JMenuItem m = in.stream().map(JMenuItem.class::cast).filter(x -> x.getText().startsWith(name)).findFirst().orElseThrow();
            if (i == path.length - 1) return m;
            in = List.of(((JMenu) m).getMenuComponents());
        }
    }

    @Test
    void theRightClickMenuShowsTheKeysOnlyWhereTheyWork() {
        SettingsStore s = open();
        MessageEditorHttpRequestResponse x = editor();
        ContextMenuEvent inEditor = Stub.of(ContextMenuEvent.class).give("messageEditorRequestResponse", Optional.of(x)).make();
        ContextMenuEvent inTable = Stub.of(ContextMenuEvent.class).give("selectedRequestResponses", List.of(x.requestResponse())).make();
        assertEquals(KeyStroke.getKeyStroke("ctrl alt Q"), item(inEditor, "Guess hidden inputs", "Query params").getAccelerator());
        assertEquals(KeyStroke.getKeyStroke("ctrl alt M"), item(inEditor, "Run the usual scans").getAccelerator());
        assertEquals("Add to group  (Ctrl+Alt+G)", item(inEditor, "Add to group").getText());
        assertNull(item(inTable, "Guess hidden inputs", "Query params").getAccelerator());
        assertEquals("Add to group", item(inTable, "Add to group").getText());
        s.set(null, "hotkey query", "");
        assertNull(item(inEditor, "Guess hidden inputs", "Query params").getAccelerator());
    }
}
