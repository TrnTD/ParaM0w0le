package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.JobState;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.ui.RequestEditor;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.add.RequestEdit;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;

import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Arrays;

/** Sua thang tren request goc cua API dang mo. Khac ban goc thi moi hien Save va Cancel. */
final class OriginalEditor {

    private final UiState state;
    private final JLabel title = Look.heading("Original request");
    private final JLabel say = Look.soft("");
    private final FlatButton cancel = new FlatButton("Cancel", this::cancel).small();
    private final FlatButton save = new FlatButton("Save", FlatButton.Style.PRIMARY, this::save).small();
    private RequestEditor editor;
    private ApiEntry api;
    /** Request goc dang mo trong khung. */
    private Req req;
    private String problem = "";
    /** Ban khong luu duoc. Sua tiep thi cau bao loi het dung. */
    private byte[] refused;

    OriginalEditor(UiState state) {
        this.state = state;
        cancel.setToolTipText("Put the saved request back");
        save.setToolTipText("Ctrl+Enter");
        cancel.setVisible(false);
        save.setVisible(false);
        // cao san bang nut, de luc nut hien ra khung request khong bi day xuong
        title.setPreferredSize(new Dimension(title.getPreferredSize().width, save.getPreferredSize().height));
    }

    void addTo(ButtonRow row) { for (Component c : new Component[]{title, say, cancel, save}) row.add(c); }

    /** Khung cua Burp kha nang, nen chi tao khi can den. */
    Component view() {
        if (editor == null) editor = state.burp.editor();
        return editor.view();
    }

    /** Goi o moi nhip cap nhat. Dang mo dung request nay roi thi khong dung vao khung, de khong mat chu dang go. */
    void show(ApiEntry a) {
        keep();
        if (a != api || a.req() != req) {
            api = a;
            req = a.req();
            view();
            editor.show(a.base(), state.drafts.of(a));
        }
        byte[] typed = state.drafts.of(a);
        cancel.setVisible(typed != null);
        save.setVisible(typed != null);
        boolean bad = typed != null && Arrays.equals(typed, refused);
        say.setText(typed == null ? "" : bad ? problem : waits(a));
        say.setForeground(bad ? Palette.now().bad() : Palette.now().soft());
    }

    private static String waits(ApiEntry a) {
        if (a.active()) return "Not saved. Saving stops the scans of this API and puts them back to not started. Finds stay.";
        boolean ran = a.jobs().stream().anyMatch(j -> j.state() != JobState.READY);
        return ran ? "Not saved. Saving puts the scans of this API back to not started. Finds stay." : "Not saved.";
    }

    /** Nho chu dang go, truoc khi sang API khac hay dung lai giao dien. */
    void keep() { if (api != null && api.req() == req) state.drafts.put(api, editor.typed()); }

    /** Request nhu dang thay cua API nay, de gui sang Repeater. Chua sua hoac chua doc duoc thi la ban goc. */
    Exchange now(ApiEntry a) {
        if (a == api) keep();
        byte[] typed = state.drafts.of(a);
        Req r = typed == null ? null : RequestEdit.read(a, typed);
        return r == null || r == a.req() ? a.base() : new Exchange(r, Resp.none());
    }

    void save() {
        keep();
        byte[] typed = api == null ? null : state.drafts.of(api);
        if (typed == null) return;
        problem = RequestEdit.save(state, api, typed);
        refused = problem.isEmpty() ? null : typed;
        if (problem.isEmpty()) reload();
        state.refresh();
    }

    private void cancel() {
        reload();
        state.refresh();
    }

    /** Bo ban dang sua, lan ve sau mo lai request goc. */
    private void reload() {
        state.drafts.put(api, null);
        api = null;
    }
}
