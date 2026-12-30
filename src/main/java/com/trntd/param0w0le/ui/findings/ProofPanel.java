package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Evidence;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.Duo;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SpreadRow;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Request va response lam bang chung cua mot ket qua, hoac request goc cua mot API. Dung chung cho tab APIs va tab Findings. */
public final class ProofPanel extends JPanel {

    private static final int COMPARE = -1;

    private final UiState state;
    private final FindingButtons buttons;
    private final OriginalEditor original;
    private final ButtonRow tabs = new ButtonRow();
    private final List<FlatButton> each = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JPanel top = Look.panel(Palette.now().panel());
    private Duo duo;
    private SideCompare compare;
    private Finding find;
    private ApiEntry api;
    /** Bang chung dang xem, COMPARE la man hinh so sanh. */
    private int at;

    /** same: ket qua nay tren cac API dang hien, cho nhung viec lam mot luc tren tat ca. */
    public ProofPanel(UiState state, FindingActions act, FindingSender send, Function<Finding, List<Finding>> same) {
        super(new BorderLayout());
        this.state = state;
        original = new OriginalEditor(state);
        buttons = new FindingButtons(state, act, send, this::exchange, same);
        SpreadRow row = new SpreadRow(tabs, buttons.row);
        top.setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(5, 10, 5, 12)));
        top.add(row);
        body.setOpaque(false);
        add(top, BorderLayout.NORTH);
        add(body);
        setBackground(Palette.now().panel());
    }

    private Exchange exchange() {
        if (find == null) return api == null ? null : original.now(api);
        if (find.evidence().isEmpty()) return find.normal();
        return find.evidence().get(Math.max(0, at)).exchange();
    }

    /** f = null: request goc cua API. Ca hai null thi de trong. */
    public void show(ApiEntry a, Finding f) {
        boolean other = f != find || f == null && a != api;
        find = f;
        api = a;
        if (other) {
            // dang so sanh ket qua truoc thi ket qua sau cung mo phan so sanh
            at = at == COMPARE && comparable() ? COMPARE : 0;
            name();
        }
        fill();
    }

    private boolean comparable() { return find != null && find.normal() != null && !find.evidence().isEmpty(); }

    private void name() {
        tabs.removeAll();
        each.clear();
        if (find == null) {
            original.addTo(tabs);
        } else {
            List<Evidence> all = find.evidence();
            for (int i = 0; i < all.size(); i++) tab(all.get(i).label(), i);
            if (all.isEmpty()) tab("Normal request", 0);
            if (comparable()) tab("Compare", COMPARE);
        }
        tabs.revalidate();
        tabs.repaint();
    }

    private void tab(String text, int i) {
        FlatButton b = new FlatButton(text, FlatButton.Style.TAB, () -> {
            at = i;
            fill();
        }).small();
        b.putClientProperty("at", i);
        each.add(b);
        tabs.add(b);
    }

    private void fill() {
        if (find == null && api != null) original.show(api); else original.keep();
        for (FlatButton b : each) b.on(b.getClientProperty("at").equals(at));
        buttons.refresh(find);
        top.revalidate();
        top.setVisible(find != null || api != null);
        body.setVisible(top.isVisible());
        if (!top.isVisible()) return;
        if (at == COMPARE) {
            if (compare == null) body.add(compare = new SideCompare(), "compare");
            cards.show(body, "compare");
            compare.show(find.normal(), exchange(), Highlight.value(find, exchange()));
            return;
        }
        // khung cua Burp kha nang, nen chi tao khi can den
        if (duo == null) body.add(duo = new Duo(state.burp.viewer()), "duo");
        cards.show(body, "duo");
        duo.edit(find == null ? original.view() : null);
        Exchange x = find == null ? api.base() : exchange();
        Highlight h = find == null ? Highlight.NONE : Highlight.of(find, x);
        boolean waiting = find == null && api.jobs().stream().noneMatch(j -> j.state().over());
        duo.show(x, h.request(), h.response(), waiting ? "No response yet. It is fetched when the first scan starts." : "The server didn't answer.");
    }

    /** Request dang xem neu a la API dang mo, khong thi request goc cua no. */
    public Exchange of(ApiEntry a) { return a != api || exchange() == null ? a.base() : exchange(); }

    /** Ctrl+R va Ctrl+I o bat ky dau trong khung nay deu gui request dang xem. Khung cua Burp tu nhan phim cua no truoc. */
    public void keys(JComponent low) {
        key(low, "control R", buttons::toRepeater);
        key(low, "control I", buttons::toIntruder);
        key(low, "control ENTER", () -> { if (find == null) original.save(); });
    }

    /** Nho request dang sua do truoc khi giao dien duoc dung lai. */
    public void close() { original.keep(); }

    private static void key(JComponent on, String key, Runnable run) {
        on.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        on.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { run.run(); }
        });
    }

    /** Menu cua ket qua dang mo, cho chuot phai o noi khac. */
    public void menu(JPopupMenu m) { buttons.menu(m); }
}
