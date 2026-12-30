package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Splits;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;

/** Request va response canh nhau trong khung cua Burp, nhu tab Repeater. */
public final class Duo extends JPanel {

    private final ExchangeViewer viewer;
    /** Khung request: ban chi doc, va ban go duoc khi co. */
    private final CardLayout cards = new CardLayout();
    private final JPanel left = new JPanel(cards);
    private Component editor;
    private final JLabel answer = Look.soft("");
    private Exchange shown;
    private String key = "";

    public Duo(ExchangeViewer viewer) {
        super(new BorderLayout());
        this.viewer = viewer;
        left.setOpaque(false);
        left.add(viewer.request(), "read");
        add(Splits.sideBySide(side("Request", left, Look.soft("")), side("Response", viewer.response(), answer), 0.5));
    }

    public static JPanel side(String title, Component message, JLabel note) {
        JPanel p = Look.panel(Palette.now().panel());
        JPanel top = Look.row(8, Look.heading(title), note);
        top.setBorder(Look.pad(4, 4, 4, 4));
        p.add(top, BorderLayout.NORTH);
        p.add(message);
        p.setPreferredSize(new Dimension(500, 200));
        return p;
    }

    /**
     * Dang mo dung cai nay roi thi thoi, de khong mat cho dang cuon trong khung cua Burp.
     * missing: cau noi khi khong co response.
     */
    public void show(Exchange e, String inRequest, String inResponse, String missing) {
        answer.setText(e != null && !e.resp().ok() ? missing : "");
        String k = inRequest + "\n" + inResponse;
        if (e == shown && k.equals(key)) return;
        shown = e;
        key = k;
        viewer.show(e, inRequest, inResponse);
    }

    /** Dat khung go duoc vao cho cua khung request. null: ve lai khung chi doc. */
    public void edit(Component e) {
        if (e != null && editor == null) left.add(editor = e, "edit");
        cards.show(left, e == null ? "read" : "edit");
    }

    /** Dat lai cau canh chu Response, khi khong doc duoc tin nhan. */
    public void say(String text) { answer.setText(text); }
}
