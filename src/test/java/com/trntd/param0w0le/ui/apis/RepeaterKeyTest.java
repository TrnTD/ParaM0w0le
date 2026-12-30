package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.support.DemoSite;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.ui.BurpActions;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.findings.ProofPanel;
import com.trntd.param0w0le.ui.findings.FindRail;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Khong con nut Send to Repeater, nen Ctrl+R o dau cung phai gui dung request dang xem. */
class RepeaterKeyTest {

    private final List<Exchange> sent = new ArrayList<>();

    private interface Check { void run(UiState s, MainTab tab, ApiEntry a, Finding f); }

    private void with(Check check) throws Exception {
        BurpActions burp = (BurpActions) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{BurpActions.class}, (p, m, args) -> {
            if (m.getName().equals("toRepeater")) sent.add((Exchange) args[0]);
            return m.invoke(DemoSite.burp(false), args);
        });
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ui(() -> {
                UiState s = new UiState(d.lab.engine, d.lab.settings, burp);
                MainTab tab = new MainTab(s);
                Finding f = d.lab.engine.findings().all().get(0);
                s.select(f);
                check.run(s, tab, d.lab.engine.api(f.apiId()), f);
                tab.close();
            });
        }
    }

    /** Phim bam khi con tro nam trong c: tim nguoc len toi khung nao nhan phim nay. */
    private static void press(Component c, String key) {
        for (Component x = c; x != null; x = x.getParent()) {
            if (!(x instanceof JComponent j)) continue;
            Object name = j.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).get(KeyStroke.getKeyStroke(key));
            if (name == null || j.getActionMap().get(name) == null) continue;
            j.getActionMap().get(name).actionPerformed(new ActionEvent(j, ActionEvent.ACTION_PERFORMED, ""));
            return;
        }
    }

    @Test
    void theKeySendsTheRequestOnTheScreen() throws Exception {
        with((s, tab, a, f) -> {
            Exchange proof = f.evidence().get(0).exchange();
            Desk.key(Desk.find(tab, ApiGrid.class, g -> true), "control R");
            press(Desk.find(tab, ProofPanel.class, p -> true), "control R");
            press(Desk.find(tab, FindRail.class, p -> true), "control R");
            assertEquals(3, sent.size());
            for (Exchange x : sent) assertSame(proof, x);
        });
    }

    @Test
    void theButtonsAreGoneAndSeveralApisSendTheirOriginals() throws Exception {
        with((s, tab, a, f) -> {
            ApisView view = Desk.find(tab, ApisView.class, v -> true);
            assertNull(Desk.button(view, "Send to Repeater"));
            assertNull(Desk.button(view, "Copy request"));
            List<ApiEntry> two = s.here().subList(0, 2);
            s.ticked.set(two, true);
            s.refresh();
            Desk.key(Desk.find(tab, ApiGrid.class, g -> true), "control R");
            assertEquals(two.stream().map(ApiEntry::base).toList(), sent);
        });
    }
}
