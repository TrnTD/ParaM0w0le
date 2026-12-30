package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.ui.BurpActions.Seen;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.util.List;
import java.util.stream.Stream;

/** Hop thoai them API: chon tu site map hoac dan vao, roi chon scan. */
public final class AddDialog extends JDialog {

    private static final int WIDTH = 860;
    /** Tu muc nay tro len thi phai bam hai lan, vi scan se gui rat nhieu request. */
    private static final int MANY_SCANS = 500;

    private final UiState state;
    private final JComponent owner;
    private final ScanPicks scans;
    private final Picker<Into> where;
    private final PasteBox paste = new PasteBox(this::changed);
    private final SeenList seen;
    private final WrapText summary = new WrapText("");
    private final WrapText warning = new WrapText("", Look.font(), Palette.now().warn());
    private final WrapText problem = new WrapText("", Look.font(), Palette.now().bad());
    private final FlatButton later = new FlatButton("Add without scans", () -> add(false));
    private final FlatButton go = new FlatButton("Add and scan", FlatButton.Style.PRIMARY, this::scan);
    private boolean sure;

    public AddDialog(JComponent owner, UiState state) { this(owner, state, null); }

    /** group: nhom duoc chon san, null neu khong. */
    public AddDialog(JComponent owner, UiState state, ApiGroup group) {
        super(SwingUtilities.getWindowAncestor(owner), "Add APIs to the scan", Dialog.ModalityType.APPLICATION_MODAL);
        this.state = state;
        this.owner = owner;
        where = where(state, group);
        scans = new ScanPicks(state.settings.usualScans(), this::changed);
        Palette p = Palette.now();
        seen = new SeenList(state, this::changed);
        Stack s = new Stack();
        s.setBorder(Look.pad(16, 20, 16, 20));
        s.put(Look.title("Add APIs to the scan"), 0);
        s.put(Look.heading("From Burp's site map"), 12);
        s.put(seen, 6);
        s.put(paste, 14);
        s.put(Look.row(8, Look.heading("Put them in"), where), 14);
        s.put(scans, 14);
        s.put(new WrapText("After adding, you can change the scans, their order and their settings for each API in Set up scans."), 8);

        // cau tom tat va canh bao nam canh nut bam, de luon thay du phan tren dang cuon
        Stack say = new Stack();
        say.put(summary, 0);
        say.put(warning, 2);
        say.put(problem, 2);
        JPanel foot = Look.panel(p.panel());
        foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, p.line()), Look.pad(10, 20, 10, 20)));
        foot.add(say);
        JPanel buttons = Look.row(8, new FlatButton("Cancel", this::dispose), later, go);
        JPanel right = Look.panel(p.panel());
        right.add(buttons, BorderLayout.EAST);
        right.setBorder(Look.pad(8, 0, 0, 0));
        foot.add(right, BorderLayout.SOUTH);
        JPanel all = Look.panel(p.panel());
        all.add(Look.scroll(s, p.panel()));
        all.add(foot, BorderLayout.SOUTH);
        setContentPane(all);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> scan(), KeyStroke.getKeyStroke("control ENTER"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        go.setToolTipText("Ctrl+Enter");
        int max = getGraphicsConfiguration().getBounds().height - 90;
        setSize(WIDTH, Math.min(max, s.heightFor(WIDTH - 20) + 150));
        setLocationRelativeTo(getOwner());
        changed();
    }

    /** Cac nhom cua host dang xem va moi nhom trong. API cua host khac thi khong vao duoc nhom da co API. */
    private static Picker<Into> where(UiState state, ApiGroup group) {
        Picker<Into> p = new Picker<Into>(() -> { }).steady().atMost(420);
        p.item("Not in a group", Into.NOWHERE);
        for (ApiGroup g : state.engine.groups().on(state.host())) p.item(g.name() + (state.engine.groups().members(g).isEmpty() ? ", no APIs yet" : ", only APIs on " + g.host()), Into.group(g));
        p.item("A new group", Into.fresh(""));
        if (group != null) p.pick(Into.group(group));
        return p;
    }

    private int count() { return seen.picked().size() + paste.requests().size(); }

    private void changed() {
        // cac phan con goi ve khi hop thoai chua dung xong
        if (seen == null || go == null) return;
        sure = false;
        int n = count();
        int k = scans.chosen().size();
        summary.text(n == 0 ? "Tick APIs above or paste a request." : Text.plural(n, "API") + " picked"
                + (k == 0 ? ", no scan chosen." : ", " + Text.plural(k, "scan") + " on each. Scans that don't fit an API are skipped."));
        warning.text(warning());
        warning.setVisible(!warning.getText().isEmpty());
        problem.text("");
        problem.setVisible(false);
        go.text("Add and scan");
        go.setEnabled(n > 0 && k > 0);
        later.setEnabled(n > 0);
        later.text(k == 0 ? "Add without scans" : "Add, start later");
        revalidate();
    }

    private String warning() {
        List<String> methods = Stream.concat(seen.picked().stream().map(Seen::method), paste.requests().stream().map(Req::method)).toList();
        long delete = methods.stream().filter("DELETE"::equals).count();
        long write = methods.stream().filter(m -> m.matches("PUT|PATCH")).count();
        String a = delete == 0 ? "" : Text.plural(delete, "API") + (delete == 1 ? " uses" : " use") + " DELETE, which can remove real data. "
                + (delete == 1 ? "It waits" : "They wait") + " until you press Resume. ";
        String b = write == 0 ? "" : Text.plural(write, "API") + (write == 1 ? " uses" : " use") + " PUT or PATCH, and every test really sends the request.";
        return (a + b).strip();
    }

    private void fail(String text) {
        problem.text(text);
        problem.setVisible(true);
        revalidate();
    }

    private void scan() {
        if (scans.chosen().isEmpty()) {
            fail("Pick at least one scan, or press Add without scans.");
            return;
        }
        long total = (long) count() * scans.chosen().size();
        if (total >= MANY_SCANS && !sure && paste.problem().isEmpty()) {
            fail(String.format("This queues %,d scans, and one scan can send hundreds of requests. Check the speed limit first, then press Add anyway.", total));
            sure = true;
            go.text("Add anyway");
            return;
        }
        add(true);
    }

    /** run = false: scan duoc tick san o tung API, cho nguoi dung bam Start. */
    private void add(boolean run) {
        // khong am tham bo qua phan dan vao bi loi
        if (!paste.problem().isEmpty()) {
            fail("Fix or clear the pasted text first. " + paste.problem());
            return;
        }
        if (count() == 0) {
            fail("Tick at least one API or paste a request.");
            return;
        }
        List<ScanKind> on = scans.chosen();
        if (!on.isEmpty()) scans.remember();
        AddJob job = new AddJob(state, List.copyOf(seen.picked()), paste.requests(), on, run, where.value());
        dispose();
        job.start(owner);
    }
}
