package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MarkIcon;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Cot trai duoi bang ket qua: mot ket qua la gi, da kiem tra ra sao, va con thay o API nao. */
final class FindingPanel extends JPanel implements Refreshable {

    /** Input co tren hang tram API thi chi hien mot phan, bam nut moi hien het. */
    private static final int FEW_APIS = 12;

    private final UiState state;
    private final Function<Finding, List<Finding>> same;
    private final Stack body = new Stack();
    private final JScrollPane scroll;
    private String key = "";
    private int openId;
    private boolean everyApi;

    /** same: ket qua nay tren nhung API ma bang dang cho thay. */
    FindingPanel(UiState state, Function<Finding, List<Finding>> same) {
        super(new BorderLayout());
        this.state = state;
        this.same = same;
        body.setBorder(Look.pad(10, 12, 16, 12));
        scroll = Look.scroll(body, Palette.now().panel());
        add(scroll);
    }

    @Override
    public void refresh() {
        Rechecks.keepGoing(this);
        Finding f = state.finding();
        List<Finding> on = f == null ? List.of() : same.apply(f);
        int hidden = f == null ? 0 : (int) state.engine.findings().all().stream().filter(x -> x.groupKey().equals(f.groupKey())).count() - on.size();
        String next = f == null ? "none" : FindingFacts.key(f) + "|" + on.hashCode() + "|" + on.stream().map(x -> x.falsePositive() + "" + x.tag().mark()).toList() + "|" + hidden;
        if (next.equals(key)) return;
        key = next;
        boolean other = f == null || f.id() != openId;
        openId = f == null ? 0 : f.id();
        if (other) everyApi = false;
        fill(f, on, hidden);
        if (other) SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    private void fill(Finding f, List<Finding> on, int hidden) {
        body.removeAll();
        if (f == null) {
            body.put(new WrapText("Select a find to see how it was confirmed."), 0);
        } else {
            FindingFacts.head(body, f);
            body.put(new WrapText(Text.capital(f.input()) + " on " + f.api() + (manyHosts() ? ", " + f.host() : "")), 1);
            FindingFacts.details(body, f);
            others(f, on, hidden);
        }
        body.revalidate();
        body.repaint();
    }

    private boolean manyHosts() { return state.engine.findings().all().stream().map(Finding::host).distinct().count() > 1; }

    private void others(Finding f, List<Finding> on, int hidden) {
        if (on.size() + hidden < 2) return;
        int wrong = (int) on.stream().filter(Finding::falsePositive).count();
        body.put(Look.heading("Found on " + Text.plural(on.size() + hidden - wrong, "API") + (wrong == 0 ? "" : ", and " + Text.plural(wrong, "false positive"))), 12);
        boolean hosts = on.stream().map(Finding::host).distinct().count() > 1;
        String host = "";
        boolean some = !everyApi && on.size() > FEW_APIS;
        // cac API cung host nam lien nhau, theo thu tu host duoc tim thay
        List<Finding> sorted = on.stream().map(Finding::host).distinct().flatMap(h -> on.stream().filter(x -> x.host().equals(h))).toList();
        Map<Integer, String> names = ApiNames.of(on, state.engine.apis());
        for (Finding x : some ? sorted.subList(0, FEW_APIS) : sorted) {
            if (hosts && !x.host().equals(host)) body.put(new WrapText(host = x.host()), 6);
            FlatButton b = new FlatButton(names.get(x.id()) + (x.falsePositive() ? " (false positive)" : ""), () -> state.select(x)).small();
            b.setHorizontalAlignment(FlatButton.LEFT);
            b.on(x.id() == f.id());
            if (x.tag().mark() != Mark.NONE) b.setIcon(new MarkIcon(x.tag().mark()));
            body.put(b, 2);
        }
        if (some) {
            body.put(Look.row(0, new FlatButton("Show all " + on.size(), () -> {
                everyApi = true;
                fill(f, on, hidden);
            }).small()), 6);
        }
        if (hidden > 0) body.put(new WrapText("The filters hide the other " + (hidden == 1 ? "one" : hidden) + "."), 6);
    }
}
