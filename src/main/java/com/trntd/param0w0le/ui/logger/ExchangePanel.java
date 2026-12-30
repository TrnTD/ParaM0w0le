package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.ui.Duo;
import com.trntd.param0w0le.ui.UiState;

import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Request va response cua dong dang chon, dat canh nhau trong khung cua Burp. */
final class ExchangePanel extends JPanel {

    private final Duo duo;
    private LoggedRequest shown;
    private String marker = "";

    ExchangePanel(UiState state) {
        super(new BorderLayout());
        duo = new Duo(state.burp.viewer());
        add(duo);
    }

    LoggedRequest shown() { return shown; }

    /** Dang mo dung dong nay roi thi thoi, de khong mat cho dang cuon trong khung cua Burp. */
    void show(LoggedRequest r, String highlight) {
        if (r != null && r == shown && highlight.equals(marker)) return;
        shown = r;
        marker = highlight;
        try {
            duo.show(r == null ? null : r.raw().read(), highlight, highlight, "The server didn't answer.");
        } catch (RuntimeException e) {
            duo.show(null, "", "", "");
            duo.say("Burp no longer has this message.");
        }
    }
}
