package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.ButtonRow;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.MarkIcon;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.util.Text;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Hang nut tren request va response cua mot ket qua, va menu chuot phai cua no.
 * Moi nut chi doi dung API dang xem: bao nham o API nay khong co nghia API khac cung nham. Muon doi het thi vao muc "On all 4 APIs".
 */
final class FindingButtons {

    private final UiState state;
    private final FindingActions act;
    private final FindingSender send;
    private final Supplier<Exchange> shown;
    private final Function<Finding, List<Finding>> same;
    private final FlatButton again = new FlatButton("Check again", () -> act().recheck(List.of(find()))).small();
    private final FlatButton wrong = new FlatButton("False positive", this::wrong) {
        /** Hai chu cung mot be rong, bam nham thi bam lai dung cho do la xong. */
        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            int most = getFontMetrics(getFont()).stringWidth("False positive") + getInsets().left + getInsets().right;
            return new Dimension(Math.max(d.width, most), d.height);
        }
    }.small();
    private final FlatButton open;
    private final MenuButton more = new MenuButton("More", this::menu);
    private final FlatButton delete = new FlatButton("Delete", this::delete).small().tone(Tone.RED);
    final ButtonRow row;
    private Finding find;

    /** shown: request dang xem. same: ket qua nay tren cac API dang hien. */
    FindingButtons(UiState state, FindingActions act, FindingSender send, Supplier<Exchange> shown, Function<Finding, List<Finding>> same) {
        this.state = state;
        this.act = act;
        this.send = send;
        this.shown = shown;
        this.same = same;
        open = new FlatButton("Open the API", () -> send.openApi(find)).small();
        again.setToolTipText("Send the same check once more to see if it is still there");
        more.small();
        row = new ButtonRow(again, wrong, open, more, delete);
    }

    private FindingActions act() { return act; }

    private Finding find() { return find; }

    /** f = null: dang xem request goc cua mot API. */
    void refresh(Finding f) {
        find = f;
        boolean any = f != null;
        for (FlatButton b : List.of(again, wrong, more, delete)) b.setVisible(any);
        open.setVisible(any && state.view() != UiState.View.APIS && send.hasApi(f));
        if (!any) return;
        wrong.text(f.falsePositive() ? "Restore" : "False positive");
        wrong.setToolTipText(f.falsePositive() ? "It is a real find. Count it again" : "Not a real find" + (others() ? " on this API" : "") + ". It stops counting, and you can restore it"
                + (others() ? ". The other APIs stay as they are" : ""));
    }

    /** Gui request dang xem, cho Ctrl+R va Ctrl+I khi con tro nam o nua duoi man hinh. */
    void toRepeater() {
        if (shown.get() == null) return;
        String api = state.api() == null ? "API" : Text.cut(state.api().label(), 40);
        send.toRepeater(shown.get(), find == null ? api : find.name());
    }

    void toIntruder() { if (shown.get() != null) send.toIntruder(shown.get()); }

    private boolean others() { return same.apply(find).size() > 1; }

    void wrong() { act.falsePositive(List.of(find), !find.falsePositive()); }

    /** Lam mot luc cho moi API cua cung input, luon noi ro so luong. */
    private JMenu everywhere(List<Finding> all) {
        JMenu m = new JMenu("On all " + Text.plural(all.size(), "API"));
        if (all.stream().anyMatch(x -> !x.falsePositive())) m.add(MenuButton.item("Mark as false positive", () -> act.falsePositive(all, true)));
        if (all.stream().anyMatch(Finding::falsePositive)) m.add(MenuButton.item("Restore", () -> act.falsePositive(all, false)));
        m.add(marks(all));
        m.add(MenuButton.item(InputGroup.noteOf(all).isEmpty() ? "Add note" : "Edit note", () -> act.note(all)));
        return m;
    }

    private JMenu marks(List<Finding> which) {
        JMenu marks = new JMenu("Highlight");
        for (Mark k : Mark.values()) {
            JMenuItem i = MenuButton.item(k.label, () -> act.highlight(which, k));
            if (k != Mark.NONE) i.setIcon(new MarkIcon(k));
            marks.add(i);
        }
        return marks;
    }

    /** Cung input con o API khac thi hoi muon xoa o dau, khong thi xoa luon. */
    private void delete() {
        List<Finding> all = same.apply(find);
        if (all.size() < 2) {
            act.delete(List.of(find));
            return;
        }
        Finding f = find;
        JPopupMenu m = new JPopupMenu();
        m.add(MenuButton.item("Delete on this API only", () -> act.delete(List.of(f))));
        m.add(MenuButton.item("Delete on all " + Text.plural(all.size(), "API"), () -> act.delete(all)));
        m.show(delete, 0, delete.getHeight() + 2);
    }

    /** Cung menu nay hien khi bam chuot phai vao mot ket qua o tab APIs. */
    void menu(JPopupMenu m) {
        Finding f = find;
        Exchange x = shown.get();
        m.add(marks(List.of(f)));
        add(m, f.tag().note().isEmpty() ? "Add note" : "Edit note", true, () -> act.note(List.of(f)));
        List<Finding> all = same.apply(f);
        if (all.size() > 1) m.add(everywhere(all));
        m.addSeparator();
        add(m, "Send to Repeater", x != null, () -> send.toRepeater(x, f.name()));
        add(m, "Send to Intruder", x != null, () -> send.toIntruder(x));
        add(m, "Send to Organizer", x != null, () -> send.toOrganizer(x));
        add(m, "Show requests in Logger", send.hasApi(f), () -> send.showRequests(f));
        m.addSeparator();
        add(m, "Copy as curl command (bash)", x != null, () -> send.copyCurl(x));
        add(m, "Copy URL", true, () -> send.copyUrls(List.of(f)));
        add(m, f.names().size() > 1 ? "Copy names" : "Copy name", true, () -> send.copyNames(List.of(f)));
        add(m, "Copy as report", true, () -> send.copyReport(List.of(f)));
    }

    private static void add(JPopupMenu m, String text, boolean enabled, Runnable action) {
        JMenuItem i = MenuButton.item(text, action);
        i.setEnabled(enabled);
        m.add(i);
    }
}
