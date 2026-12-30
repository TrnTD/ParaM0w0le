package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Picker;
import com.trntd.param0w0le.ui.kit.SearchField;
import com.trntd.param0w0le.ui.kit.Shown;
import com.trntd.param0w0le.util.Text;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/** Cac o loc cua Logger, va bo loc theo host chi bat duoc tu menu chuot phai. */
final class LoggerFilters {

    /** Tim trong noi dung phai doc het bo nho Logger, nen cho go xong moi tim. */
    private static final int TYPING_MS = 250;

    private final UiState state;
    private final LoggerMemory memory;
    private final Runnable onChange;
    private final Timer typing = new Timer(TYPING_MS, e -> changed());
    private final SearchField search = new SearchField("Search path or API", 18, typing::restart);
    private final FlatButton inside = new FlatButton("Search inside messages", this::toggleInside);
    private final ApiPicker api;
    private final Picker<ScanKind> kind = new Picker<>(this::changed);
    private final Picker<Integer> status = new Picker<>(this::changed);
    private final Picker<TagFilter> tag = new Picker<>(this::changed);
    private final FlatButton hostChip = new FlatButton("", () -> pinHost("")).small();
    private final FlatButton clear = new FlatButton("Clear filters", this::clear).small();
    private final JPanel chips = Look.row(6, hostChip, clear);
    private String pinnedHost;

    LoggerFilters(UiState state, LoggerMemory memory, Runnable onChange) {
        this.state = state;
        this.memory = memory;
        this.onChange = onChange;
        typing.setRepeats(false);
        search.setToolTipText("Looks at the method, host, path, API and your notes");
        api = new ApiPicker(state, true, this::changed);
        api.refresh(state.engine.apis());
        kind.item("Any scan", null).atMost(140);
        for (ScanKind k : ScanKind.values()) kind.item(k.label, k);
        status.item("Any status", -1).item("2xx", 2).item("3xx", 3).item("4xx", 4).item("5xx", 5).item("No answer", 0);
        for (TagFilter t : List.of(TagFilter.ANY, TagFilter.MARKED, TagFilter.NOTED)) tag.item(t.label(), t);
        for (Mark m : Mark.values()) if (m != Mark.NONE) add(TagFilter.of(m));
        hostChip.setToolTipText("Click to show other hosts too");
        restore();
    }

    private void add(TagFilter t) {
        tag.item(t.label(), t);
        // moi lan dung lai giao dien la mot doi tuong moi, nen nhan ra mau cu bang ten
        if (memory.filter.tag().label().equals(t.label())) tag.pick(t);
    }

    private void restore() {
        LoggerFilter f = memory.filter;
        search.setText(memory.search);
        typing.stop();
        inside.on(f.inMessages());
        api.pick(memory.api);
        kind.pick(f.kind());
        status.pick(f.status());
        if (f.tag() == TagFilter.MARKED || f.tag() == TagFilter.NOTED) tag.pick(f.tag());
        pinnedHost = f.host();
        showChips();
    }

    List<Component> parts() { return new ArrayList<>(List.of(search, inside, api, kind, status, tag)); }

    /** Cac bo loc dang ghim va nut bo loc, chi hien khi co. */
    JPanel chips() { return chips; }

    /** Chu can to sang trong tin nhan dang mo. */
    String marker() { return inside.on() ? search.getText().strip() : ""; }

    LoggerFilter wanted() {
        return new LoggerFilter(search.query(), inside.on(), kind.value(), status.value(), api.apiId(), pinnedHost, tag.value());
    }

    /** Ten API khi nguoi dung chon "Selected API", vi luc do nut khong ghi ro la API nao. */
    String onlyApi() {
        return api.value() != ApiPicker.SELECTED ? "" : state.api() == null ? "the selected API" : state.api().label();
    }

    /** Goi moi nhip. API dang loc bi xoa thi hien lai moi API, vi request cua no van con trong Logger. */
    void refresh() { if (api.refresh(state.engine.apis())) remember(); }

    private void toggleInside() {
        inside.on(!inside.on());
        changed();
    }

    private void changed() {
        remember();
        onChange.run();
    }

    private void remember() {
        typing.stop();
        memory.filter = wanted();
        memory.search = search.getText();
        memory.api = api.value();
        showChips();
    }

    private void showChips() {
        hostChip.text("Host: " + Text.cut(pinnedHost, 60) + "  ×");
        hostChip.setVisible(!pinnedHost.isEmpty());
        clear.setVisible(wanted().active());
        chips.setVisible(clear.isVisible());
    }

    /** API da bi xoa thi khong con trong o loc, nen tim theo ten cua no. */
    void only(LoggedRequest r) {
        if (listed(r)) {
            onlyApi(r.apiId());
            return;
        }
        api.pick(ApiPicker.EVERY);
        search.setText(Shown.text(r.api()));
        changed();
    }

    boolean listed(LoggedRequest r) { return state.engine.api(r.apiId()) != null; }

    private void onlyApi(int id) {
        api.pick(id);
        changed();
    }

    void only(ScanKind k) {
        kind.pick(k);
        changed();
    }

    void pinHost(String host) {
        pinnedHost = host;
        changed();
    }

    void clear() { reset(ApiPicker.EVERY); }

    /** Chi hien API nay. Bo moi bo loc khac, vi chung co the giau mat request nguoi dung vua bam de xem. */
    void show(int apiId) { reset(apiId); }

    private void reset(int apiId) {
        search.setText("");
        inside.on(false);
        kind.pick(null);
        status.pick(-1);
        tag.pick(TagFilter.ANY);
        pinnedHost = "";
        onlyApi(apiId);
    }
}
