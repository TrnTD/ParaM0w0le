package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.Refreshable;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MenuButton;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Tone;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

/** Nhat ky o duoi cung. Moi lan scan la mot dong, bam vao de xem tung buoc. Dong lai thi con mot dong mong. */
public final class LogPanel extends JPanel implements Refreshable {

    /** Viec cua cua so chinh: thu gon hoac phong to khung nay. */
    public interface Dock {
        void collapsed(boolean v);

        void maximised(boolean v);
    }

    private final UiState state;
    private final Dock dock;
    private final LogMemory memory;
    private final RunBook book;
    private final RunsPane pane;
    final LogActions actions;
    private final LogBar bar = new LogBar();
    private final LogStrip strip = new LogStrip(this::flip);
    private final JPanel opened = Look.panel(Palette.now().panel());
    private final List<LevelButton> levels = new ArrayList<>();
    private final ApiPicker api;
    private final SearchField search = new SearchField("Search log", 14, this::filter).small();
    final MenuButton more = new MenuButton("More").small();
    private final JLabel nothing = Look.soft("");
    private final FlatButton clear = new FlatButton("Clear filters", this::clearFilters).small();
    private final JPanel notice = Look.row(10, nothing, clear);
    /** Cac lan scan qua duoc bo loc. */
    private List<LogRun> shown = List.of();
    /** API dang loc, 0 la khong loc. */
    private int apiId;
    private boolean ready;

    public LogPanel(UiState state, Dock dock) {
        super(new BorderLayout());
        this.state = state;
        this.dock = dock;
        this.memory = LogMemory.of(state);
        this.book = new RunBook(state.engine.log());
        this.api = new ApiPicker(state, true, this::filter);
        this.actions = new LogActions(state, memory, this::filter);
        this.pane = new RunsPane(state, actions);
        setBackground(Palette.now().panel());
        api.small();
        api.pick(memory.api);
        search.setText(memory.search);
        fillBar();
        actions.menu(new LogActions.Source(pane.table, this::one, () -> pane.pickedLines(false), () -> pane.pickedLines(true)), m -> m
                .item(() -> pane.one() != null && pane.opened(pane.one().run()) ? "Hide its steps" : "Show its steps", "SPACE",
                        () -> pane.narrow() && pane.one() != null && pane.one().run().scan() != null, () -> pane.flip(pane.one().run()))
                .item("Go to the newest line", "ESCAPE", pane::newest)
                .separator());
        LogTable steps = pane.steps.table;
        actions.menu(new LogActions.Source(steps, () -> steps.getSelectedRowCount() == 1 ? pane.steps.at(steps.getSelectedRow()) : null,
                steps::picked, steps::picked), m -> m.item("Go to the newest line", "ESCAPE", pane::newest).separator());
        notice.setBorder(Look.pad(6, 14, 6, 14));
        JPanel body = Look.panel(Palette.now().panel());
        // bang van o do khi khong co dong nao, de Ctrl+Z con dung duoc
        body.add(notice, BorderLayout.NORTH);
        body.add(pane);
        opened.add(bar, BorderLayout.NORTH);
        opened.add(body);
        ready = true;
        filter();
        showSize();
        restoreSize();
    }

    private LogEntry one() { return pane.one() == null ? null : RunsPane.line(pane.one(), actions); }

    private void fillBar() {
        bar.left(new LogToggle(true, this::flip));
        for (LogLevel l : LogLevel.values()) {
            LevelButton b = new LevelButton(l, () -> toggle(l));
            levels.add(b);
            bar.left(b);
        }
        bar.left(api);
        bar.left(search);
        bar.right(more);
        bar.shrinks(api, 98).shrinks(search, 78);
        more.item(() -> anyPicked() ? "Copy the selected lines" : "Copy every line shown", () -> !lines().isEmpty(), Tone.PLAIN, () -> actions.copy(table(), lines()))
                .item(() -> anyPicked() ? "Save the selected lines to a file" : "Save every line shown to a file", () -> !lines().isEmpty(), Tone.PLAIN, () -> actions.save(table(), lines()))
                .item(actions::undoText, actions::canUndo, Tone.PLAIN, actions::undo)
                .item(() -> memory.maximised ? "Back to normal size" : "Fill the window", () -> true, Tone.PLAIN, this::toggleMax)
                .item(() -> "Clear log", () -> state.engine.log().size() > 0, Tone.RED, () -> actions.clear(pane.table));
    }

    private JTable table() { return pane.steps.table.getSelectedRowCount() > 0 && !pane.narrow() ? pane.steps.table : pane.table; }

    private boolean anyPicked() { return table().getSelectedRowCount() > 0; }

    /** Cac dong dang chon, khong chon gi thi moi dong dang hien. */
    private List<LogEntry> lines() {
        if (table() == pane.steps.table) return pane.steps.table.picked();
        return anyPicked() ? pane.pickedLines(false) : shown.stream().flatMap(r -> r.lines(memory.levels).stream()).toList();
    }

    private void toggle(LogLevel l) {
        if (!memory.levels.remove(l)) memory.levels.add(l);
        filter();
    }

    /** Bo loc theo API va theo chu. Neu van khong thay gi thi la vi cac muc do dang tat, nen bat het len. */
    private void clearFilters() {
        api.pick(ApiPicker.EVERY);
        search.setText("");
        filter();
        if (!shown.isEmpty()) return;
        memory.levels.addAll(List.of(LogLevel.values()));
        filter();
    }

    private void toggleMax() {
        memory.maximised = !memory.maximised;
        dock.maximised(memory.maximised);
    }

    private void flip() {
        // dang phong to ma thu gon thi tra ve co thuong truoc, de lan sau mo lai dung cho
        if (memory.maximised) toggleMax();
        memory.collapsed = !memory.collapsed;
        showSize();
        dock.collapsed(memory.collapsed);
        filter();
    }

    private void showSize() {
        removeAll();
        add(memory.collapsed ? strip : opened);
        revalidate();
        repaint();
    }

    /** Bao mot cau tren dong log. False neu khung log dang mo, khi do khong co cho de hien. */
    public boolean say(String text, String button, Runnable action) {
        if (memory.collapsed) strip.say(text, button, action);
        return memory.collapsed;
    }

    public void close() { strip.quiet(); }

    public boolean isCollapsed() { return memory.collapsed; }

    public int closedHeight() { return strip.getPreferredSize().height; }

    /** Khung vua dung chua co kich thuoc, nen doi lan xep dau tien roi moi phong to lai. Luc dong san thi cua so chinh tu lo. */
    private void restoreSize() {
        if (memory.collapsed || !memory.maximised) return;
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                removeComponentListener(this);
                dock.maximised(true);
            }
        });
    }

    private boolean matches(LogRun r) { return (apiId == ApiPicker.EVERY || r.apiId() == apiId) && r.contains(search.query()); }

    @Override
    public void refresh() {
        // API dang loc bi xoa, hoac nguoi dung chon API khac ben tab APIs
        if (api.refresh(state.engine.apis()) || api.apiId() != apiId || book.pull()) filter();
        else if (!memory.collapsed) pane.live();
    }

    /** Loc lai tu dau, ca khi chi co them dong moi: moi dong lon da co san chu de tim va so dong tung muc do. */
    private void filter() {
        if (!ready) return;
        book.pull();
        memory.api = api.value();
        memory.search = search.getText();
        apiId = api.apiId();
        if (memory.collapsed) {
            strip.show(state.engine.log().newest(), l -> count(book.runs(), l));
            return;
        }
        List<LogRun> matching = book.runs().stream().filter(this::matches).toList();
        shown = matching.stream().filter(r -> r.has(memory.levels)).toList();
        for (LevelButton b : levels) {
            b.on(memory.levels.contains(b.level()));
            b.count(count(matching, b.level()));
        }
        boolean empty = book.runs().isEmpty();
        notice.setVisible(shown.isEmpty());
        nothing.setText(empty ? "Nothing in the log yet." : "Nothing matches these filters.");
        clear.setVisible(!empty);
        pane.show(shown, memory.levels);
    }

    private static int count(List<LogRun> runs, LogLevel l) { return runs.stream().mapToInt(r -> r.count(l)).sum(); }
}
