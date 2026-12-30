package com.trntd.param0w0le;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import com.trntd.param0w0le.burp.BurpLink;
import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.MainTab;
import com.trntd.param0w0le.ui.UiState;

import javax.swing.SwingUtilities;

/** Diem vao cua Burp. Chi noi cac phan lai voi nhau. */
public class ParaM0w0leExtension implements BurpExtension {

    private static final String NAME = "ParaM0w0le";

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName(NAME);
        SettingsStore settings = new SettingsStore();
        EventLog log = new EventLog();
        BurpLink burp = new BurpLink(api, settings, log);
        api.extension().registerUnloadingHandler(burp::close);
        SwingUtilities.invokeLater(() -> {
            try {
                MainTab tab = new MainTab(new UiState(burp.engine(), settings, burp));
                api.extension().registerUnloadingHandler(() -> SwingUtilities.invokeLater(tab::close));
                api.userInterface().registerSuiteTab(NAME, tab);
            } catch (RuntimeException e) {
                // loi tren luong giao dien khong tu hien trong Burp
                api.logging().logToError("Couldn't build the ParaM0w0le tab", e);
            }
        });
        log.info("Ready. Right-click a request in Burp, or press Add APIs");
    }
}
