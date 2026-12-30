package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.engine.ScanEngine;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.SettingsStore;
import com.trntd.param0w0le.ui.apis.TableMemory;
import com.trntd.param0w0le.ui.kit.Undos;

import java.util.List;
import java.util.function.Consumer;

/** Nhung gi nguoi dung dang chon. Giu qua lan dung lai giao dien khi Burp doi mau. */
public final class UiState {

    public enum View { APIS, FINDINGS, LOGGER, SETTINGS }

    public final ScanEngine engine;
    public final SettingsStore settings;
    public final BurpActions burp;

    /** Viec da lam o tab APIs va cua so Set up scans. */
    public final Undos undo = new Undos();
    /** Viec da lam o tab Findings. */
    public final Undos undoFinds = new Undos();
    /** API nguoi dung tick de lam chung mot viec. */
    public final Ticked ticked = new Ticked();
    /** Request goc dang sua do, chua bam Save. */
    public final Drafts drafts = new Drafts();
    /** Cach dang xem bang API: sap xep, be rong cot, nhom thu gon. */
    public final TableMemory table = new TableMemory();
    /** Cua so Set up scans dang mo. */
    public boolean setupOpen;
    /** Scan dang mo cai dat trong cua so do. */
    public ScanKind kind = ScanKind.HEADER;
    private final FitCache fits;
    private View view = View.APIS;
    private int apiId;
    /** API mo lan cuoi o tung host khac. */
    private final java.util.Set<Integer> lastOpen = new java.util.HashSet<>();
    /** 0 khi dang xem request goc cua API. */
    private int findingId;
    /** API ma Logger phai chuyen sang o lan ve toi, 0 neu khong co. */
    private int loggerApi;
    /** Ket qua co so lon hon so nay la moi, tinh tu lan cuoi mo tab Findings. */
    private int seenFinding;
    /** Ket qua co so lon hon so nay chua duoc bao cho nguoi dung. */
    private int saidFinding;
    private Consumer<View> onView = v -> { };
    private Runnable refresh = () -> { };

    public UiState(ScanEngine engine, SettingsStore settings, BurpActions burp) {
        this.engine = engine;
        this.settings = settings;
        this.burp = burp;
        this.fits = new FitCache(settings);
        this.seenFinding = newest();
        this.saidFinding = seenFinding;
    }

    /** Vi sao scan nay khong hop voi API nay, rong neu hop. */
    public String whyNot(ApiEntry a, ScanKind k) { return fits.whyNot(a, k); }

    void wire(Consumer<View> onView, Runnable refresh) {
        this.onView = onView;
        this.refresh = refresh;
    }

    /** Ve lai ngay, khong cho nhip tiep theo. */
    public void refresh() { refresh.run(); }

    public View view() { return view; }

    public void go(View v) {
        view = v;
        if (v == View.APIS && finding() != null) apiId = finding().apiId();
        onView.accept(v);
        refresh();
    }

    public ApiEntry api() {
        ApiEntry a = engine.api(apiId);
        if (a != null) return a;
        List<ApiEntry> all = engine.apis();
        if (all.isEmpty()) return null;
        apiId = all.get(0).id();
        return all.get(0);
    }

    /** Host cua API dang mo. Bang API moi lan chi hien mot host. Rong neu chua co API nao. */
    public String host() { return api() == null ? "" : api().req().service().origin(); }

    /** Cac API cua host dang xem. */
    public List<ApiEntry> here() {
        String host = host();
        return engine.apis().stream().filter(a -> a.req().service().origin().equals(host)).toList();
    }

    /** Doi sang host khac, mo lai API da mo lan cuoi o host do. */
    public void host(String to) {
        if (to == null || to.equals(host())) return;
        table.otherHost();
        List<ApiEntry> there = engine.apis().stream().filter(a -> a.req().service().origin().equals(to)).toList();
        if (there.isEmpty()) return;
        select(there.stream().filter(a -> lastOpen.contains(a.id())).findFirst().orElse(there.get(0)));
    }

    public void select(ApiEntry a) {
        String was = host();
        if (!was.isEmpty() && !was.equals(a.req().service().origin())) {
            here().forEach(x -> lastOpen.remove(x.id()));
            lastOpen.add(apiId);
        }
        apiId = a.id();
        Finding f = finding();
        if (f == null || f.apiId() != apiId) findingId = 0;
        refresh();
    }

    /** Ket qua nguoi dung da bam mo. null: dang xem request goc, khong tu nhay sang ket qua vi ho co the dang go. */
    public Finding finding() { return findingId == 0 ? null : engine.findings().byId(findingId); }

    public void select(Finding f) {
        findingId = f.id();
        if (view != View.FINDINGS) apiId = f.apiId();
        refresh();
    }

    /** Xem request goc cua API dang mo thay vi mot ket qua. */
    public void showOriginal() {
        findingId = 0;
        refresh();
    }

    /** API dang duoc lam viec: cac API da tick, khong tick gi thi la API dang mo. */
    public List<ApiEntry> chosen() {
        List<ApiEntry> on = ticked.of(here());
        return !on.isEmpty() ? on : api() == null ? List.of() : List.of(api());
    }

    private int newest() { return engine.findings().all().stream().mapToInt(Finding::id).max().orElse(0); }

    /** So ket qua moi ma nguoi dung chua xem. Dang o tab Findings thi coi nhu da xem. */
    long newFindings() {
        if (view == View.FINDINGS) seenFinding = Math.max(seenFinding, newest());
        return engine.findings().all().stream().filter(f -> f.id() > seenFinding && !f.falsePositive()).map(Finding::groupKey).distinct().count();
    }

    /** Cac ket qua moi tu lan hoi truoc, moi cai chi tra ve mot lan. */
    List<Finding> takeFresh() {
        int from = saidFinding;
        saidFinding = Math.max(from, newest());
        return saidFinding == from ? List.of() : engine.findings().all().stream().filter(f -> f.id() > from && !f.falsePositive()).toList();
    }

    /** Sang tab APIs va mo ket qua nay. */
    public void open(Finding f) {
        findingId = f.id();
        apiId = f.apiId();
        go(View.APIS);
    }

    /** Mo Logger va chi hien request cua API nay. */
    public void showRequests(ApiEntry a) {
        view = View.LOGGER;
        apiId = a.id();
        loggerApi = apiId;
        onView.accept(view);
        refresh();
    }

    /** So cua API vua duoc yeu cau trong showRequests(), chi tra ve mot lan. 0 neu khong ai yeu cau. */
    public int takeLoggerApi() {
        int v = loggerApi;
        loggerApi = 0;
        return v;
    }
}
