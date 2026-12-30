package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Hotkey;
import com.trntd.param0w0le.settings.Level;
import com.trntd.param0w0le.settings.PathSetting;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingInput;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.LinkButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.SideRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Switch;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.concurrent.CompletableFuture;

/**
 * Mot muc cai dat o mot tang: dung chung, mac dinh cua mot scan, hay rieng cua vai API.
 * Cac o duoc giu nguyen khi gia tri doi, nho vay khong mat focus va khong mat chu dang go.
 */
public final class SettingRow extends Stack {

    private static final int PAUSE_MS = 600;

    private final Level level;
    private final Setting setting;
    private final PathSetting path;
    private final Hotkey hotkey;
    private final LinkButton reset;
    private final Switch toggle;
    private final SearchField field;
    /** Tat phim tat nay. */
    private final FlatButton off = new FlatButton("Turn off", () -> save("")).small();
    private final WrapText message = new WrapText("", Look.font(), Palette.now().bad());
    private String shown = "";
    /** Chu da dien vao o lan cuoi, khac voi chu dang co nghia la nguoi dung dang go. */
    private String filled = "";
    /** Chu trong o khong luu duoc. */
    private boolean invalid;
    /** Ngung go mot chut la tu luu, khong can Enter. */
    private final Timer pause = new Timer(PAUSE_MS, e -> paused());
    /** Da tu luu trong luc con dang go. Esc thi tra lai gia tri truoc do. */
    private boolean autosaved;
    private boolean wasMixed;

    public SettingRow(SettingsStore store, ScanKind kind, Setting setting) { this(Level.shared(store, kind), setting); }

    public SettingRow(Level level, Setting setting) {
        this.level = level;
        this.setting = setting;
        this.path = PathSetting.of(setting);
        this.hotkey = Hotkey.of(setting);
        pause.setRepeats(false);
        setBorder(BorderFactory.createCompoundBorder(Look.lineBelow(), Look.pad(6, 0, 6, 0)));
        reset = new LinkButton("Reset", this::reset).small();
        boolean onOff = setting.value() instanceof Boolean;
        toggle = onOff ? new Switch(setting.label(), false, v -> save(String.valueOf(v))) : null;
        field = onOff ? null : field();

        JLabel name = Look.label(setting.label());
        name.setToolTipText(origin(setting));
        Stack words = new Stack();
        words.put(new NameLine(name, reset), 0);
        words.put(new WrapText(setting.help(), Look.font(-1), Palette.now().soft()), 1);
        if (path == null) {
            put(new SideRow(words, onOff ? toggle : hotkey == null ? field : Look.row(6, field, off)), 0);
        } else {
            // duong dan dai, de o nhap chiem ca be ngang
            put(words, 0);
            JPanel file = new JPanel(new BorderLayout(6, 0));
            file.setOpaque(false);
            file.add(field);
            file.add(new FlatButton("Browse", this::browse).small(), BorderLayout.EAST);
            put(file, 4);
        }
        put(message, 2);
        message.setVisible(false);
        refresh();
    }

    /** Ten goc trong Param Miner va vi sao mac dinh khac, hien khi dua chuot vao ten. */
    static String origin(Setting s) {
        if (s.added()) return "New, not in Param Miner";
        String was = s.original() == null ? "" : ", " + SettingInput.plain(s.original()) + " by default";
        return "Param Miner: " + s.key() + was + (s.why().isEmpty() ? "" : ". " + s.why());
    }

    private SearchField field() {
        SearchField f = (hotkey != null ? new HotkeyBox(this::save) : new SearchField("", setting.value() instanceof Integer ? 6 : 11, this::typed)).small();
        f.getAccessibleContext().setAccessibleName(setting.label());
        f.addActionListener(e -> save(f.getText()));
        f.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) { if (!untouched()) save(f.getText()); else if (invalid) showValue(); }
        });
        // Esc bo chu dang go, khong phai xoa trang nhu o tim kiem
        f.getActionMap().put("clear", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) { undoTyping(); }
        });
        return f;
    }

    private Object value() { return level.value(setting.key()); }

    /** Doc lai gia tri, vi no co the bi doi o noi khac. Goi moi nhip nen chi lam khi co thay doi. */
    public void refresh() {
        boolean changed = level.isChanged(setting.key());
        boolean mixed = level.mixed(setting.key());
        String next = value() + "|" + changed + "|" + mixed + "|" + level.inherited(setting.key()) + "|" + (path == null || path.used(level)) + "|" + level.problem(setting.key());
        if (next.equals(shown)) return;
        shown = next;
        reset.setVisible(changed);
        reset.text(level.base() ? "Reset" : "Changed, use the default (" + SettingInput.plain(level.inherited(setting.key())) + ")");
        if (toggle != null) toggle.show(!mixed && (Boolean) value(), mixed);
        else if (!invalid && !autosaved && (!field.isFocusOwner() || field.getText().equals(filled))) showValue();
        off.setEnabled(hotkey != null && !String.valueOf(value()).isEmpty());
        checkFile();
        revalidate();
        repaint();
    }

    private void showValue() {
        invalid = false;
        // nhieu API ma moi API mot gia tri thi de trong, go vao la doi cho ca nhom
        boolean mixed = level.mixed(setting.key());
        autosaved = false;
        wasMixed = mixed;
        String v = mixed ? "" : String.valueOf(value());
        field.placeholder(mixed ? "Mixed" : hotkey != null ? "Off" : "");
        filled = v;
        if (!field.getText().equals(v)) field.setText(v);
        pause.stop();
        say(level.problem(setting.key()));
        checkFile();
    }

    /** Dang sua thi khong bao loi tung chu, chi bo loi cu khi chu da dung. */
    private void typed() {
        if (invalid && SettingInput.problem(setting, field.getText()).isEmpty()) {
            invalid = false;
            say("");
        }
        // duong dan go do dang chua phai la mot file, nen chi luu khi roi o hoac Enter
        if (path == null) pause.restart();
    }

    private boolean untouched() { return !autosaved && field.getText().equals(filled); }

    private void paused() {
        String text = field.getText();
        // vua xoa trang de go so khac thi chua phai loi
        if (untouched() || text.isBlank() && setting.value() instanceof Integer || !store(text)) return;
        autosaved = true;
        refresh();
    }

    private void undoTyping() {
        if (autosaved && !wasMixed) level.set(setting.key(), filled);
        showValue();
        refresh();
    }

    private void save(String text) {
        if (!store(text)) return;
        if (field != null) showValue();
        refresh();
    }

    /** False neu chu nay khong hop le, luc do noi ro vi sao. */
    private boolean store(String text) {
        String problem = hotkey != null ? hotkey.problem(text, level) : SettingInput.problem(setting, text);
        if (!problem.isEmpty()) {
            invalid = true;
            say(problem + " Not saved, still using " + (String.valueOf(value()).isEmpty() && hotkey != null ? "none" : SettingInput.plain(value())) + ".");
            return false;
        }
        String clean = SettingInput.clean(setting, text);
        if (level.mixed(setting.key()) || !setting.clean(clean).equals(value())) level.set(setting.key(), clean);
        if (field != null) field.showSaved();
        return true;
    }

    private void reset() {
        level.reset(setting.key());
        // nut nay sap an di, dua focus sang o ben canh de ban phim khong bi lac
        (toggle != null ? toggle : field).requestFocusInWindow();
        if (field != null) showValue();
        refresh();
    }

    private void browse() {
        String picked = PathBrowse.ask(path, this, String.valueOf(value()));
        if (picked != null) save(picked);
    }

    private void checkFile() {
        if (path == null || invalid) return;
        String now = String.valueOf(value());
        boolean used = path.used(level);
        // o mang co the cham, khong doc dia tren luong giao dien
        CompletableFuture.supplyAsync(() -> path.problem(now, used)).thenAccept(p -> SwingUtilities.invokeLater(() -> {
            if (!invalid && now.equals(String.valueOf(value())) && used == path.used(level)) say(p);
        }));
    }

    private void say(String text) {
        if (text.equals(message.getText())) return;
        message.text(text);
        message.setVisible(!text.isEmpty());
        revalidate();
        repaint();
    }

    /** Loi dang hien duoi muc nay, rong neu khong co. */
    String message() { return message.getText(); }
}
