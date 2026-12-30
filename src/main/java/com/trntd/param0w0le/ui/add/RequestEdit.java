package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.engine.SetupBefore;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Luu request goc nguoi dung vua sua, co Undo. */
public final class RequestEdit {

    private RequestEdit() { }

    /** Request nhu dang thay trong khung, null neu chua doc duoc. */
    public static Req read(ApiEntry api, byte[] typed) {
        try {
            return EditedRequest.read(api.req(), typed);
        } catch (Bad e) {
            return null;
        }
    }

    /** Rong neu da luu. Khong thi la cau noi vi sao chua luu duoc. */
    public static String save(UiState state, ApiEntry api, byte[] typed) {
        try {
            Req now = EditedRequest.read(api.req(), typed);
            return now == api.req() || change(state, api, new Exchange(now, Resp.none())) ? "" : "The same request is already in the list.";
        } catch (Bad e) {
            return e.getMessage();
        }
    }

    private static boolean change(UiState state, ApiEntry api, Exchange to) {
        Exchange was = api.base();
        String name = Text.cut(api.label(), 60);
        SetupBefore jobs = SetupBefore.of(state.engine, List.of(api));
        if (!state.engine.edit(api, to)) return false;
        state.undo.setup("Edit " + name, () -> {
            state.engine.edit(api, was);
            jobs.undo(state.engine);
            state.refresh();
        });
        return true;
    }
}
