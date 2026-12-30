package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.engine.AddResult;
import com.trntd.param0w0le.engine.GroupsBefore;
import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.ui.BurpActions.Seen;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.apis.ApiActions;
import com.trntd.param0w0le.ui.kit.Toast;
import com.trntd.param0w0le.util.Text;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

/** Doc noi dung tung request roi dua vao danh sach. Lam o luong khac vi co the co hang nghin cai. */
record AddJob(UiState state, List<Seen> picked, List<Req> pasted, List<ScanKind> scans, boolean run, Into into) {

    void start(JComponent near) {
        Thread.ofVirtual().start(() -> {
            List<Exchange> all = new ArrayList<>();
            int lost = 0;
            for (Seen s : picked) {
                try {
                    all.add(s.load().get());
                } catch (RuntimeException e) {
                    lost++;
                }
            }
            for (Req r : pasted) all.add(new Exchange(r, Resp.none()));
            GroupsBefore groups = state.engine.groups().before();
            AddResult r = state.engine.groups().add(all, scans, run, into);
            if (run) state.engine.wake();
            String say = say(r, lost);
            state.engine.log().info(say);
            SwingUtilities.invokeLater(() -> {
                if (!r.added().isEmpty()) state.select(r.added().get(0));
                if (r.added().isEmpty()) {
                    Toast.show(near, say);
                    return;
                }
                Runnable undo = state.undo.push("Add " + ApiActions.name(r.added()), () -> {
                    state.engine.remove(r.added());
                    groups.undo();
                    state.refresh();
                });
                Toast.undo(near, say, undo);
            });
        });
    }

    private String say(AddResult r, int lost) {
        StringBuilder say = new StringBuilder(r.added().isEmpty() ? "Nothing added" : "Added " + Text.plural(r.added().size(), "API"));
        if (r.same() > 0) say.append(", skipped ").append(r.same()).append(" that look the same as one in your list");
        if (r.filtered() > 0) say.append(", skipped ").append(r.filtered()).append(" because of your filters in Settings");
        if (lost > 0) say.append(", couldn't read ").append(lost).append(" from Burp");
        long held = r.added().stream().filter(a -> !a.holdReason().isEmpty()).count();
        if (held > 0) say.append(". ").append(held).append(held == 1 ? " uses DELETE and waits" : " use DELETE and wait").append(" until you press Resume");
        else if (run && state.engine.paused() && !r.added().isEmpty() && !scans.isEmpty()) say.append(". Everything is paused");
        return say.toString();
    }
}
