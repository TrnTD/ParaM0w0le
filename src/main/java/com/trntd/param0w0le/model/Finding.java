package com.trntd.param0w0le.model;

import com.trntd.param0w0le.net.Exchange;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;

/** Mot ket qua. Bat bien, tru nhung gi nguoi dung danh dau. */
public final class Finding {

    /** Nang nhat len dau, bao nham xuong cuoi, con lai theo thu tu tim thay. */
    /** Danh dau bao nham khong lam ket qua doi cho. */
    public static final Comparator<Finding> PLACE = Comparator.comparing(Finding::severity).thenComparingInt(Finding::id);
    /** Cai bao nham xuong cuoi. */
    public static final Comparator<Finding> ORDER = Comparator.comparing((Finding f) -> f.falsePositive()).thenComparing(PLACE);

    /** Tieu de cua ket qua gom cac ten lam server khong tra loi. Ten cua no la ca danh sach. */
    public static final String NO_ANSWER = "No answer";
    public static final String BETWEEN = ", ";

    private final int id;
    private final int apiId;
    private final String api;
    private final String host;
    private final ScanKind kind;
    private final String name;
    private final String input;
    private final Severity severity;
    private final String title;
    private final String summary;
    private final String marker;
    private final Exchange normal;
    private final List<Evidence> evidence;
    private final List<CheckNote> checks;
    private final Tag tag = new Tag();
    private volatile boolean falsePositive;

    private Finding(int id, ApiEntry api, Draft d) {
        this.id = id;
        this.apiId = api.id();
        this.api = api.label();
        this.host = api.req().service().host();
        this.kind = d.kind;
        this.name = d.name;
        this.input = d.input;
        this.severity = d.severity;
        this.title = d.title;
        this.summary = d.summary;
        this.marker = d.marker;
        this.normal = d.normal;
        this.evidence = List.copyOf(d.evidence);
        this.checks = List.copyOf(d.checks);
    }

    public int id() { return id; }
    public int apiId() { return apiId; }
    public String api() { return api; }
    public String host() { return host; }
    public ScanKind kind() { return kind; }
    /** Ten input, vi du x-forwarded-host. */
    public String name() { return name; }
    public boolean noAnswer() { return title.equals(NO_ANSWER); }
    /** Tung ten, vi ket qua "No answer" gom nhieu ten. */
    public List<String> names() { return noAnswer() ? List.of(name.split(BETWEEN)) : List.of(name); }
    /** Loai input bang chu thuong, vi du "header". */
    public String input() { return input; }
    public Severity severity() { return severity; }
    public String title() { return title; }
    public String summary() { return summary; }
    /** Doan chu de to sang trong response, co the rong. */
    public String marker() { return marker; }
    /** Response binh thuong de so sanh, co the null. */
    public Exchange normal() { return normal; }
    public List<Evidence> evidence() { return evidence; }
    public List<CheckNote> checks() { return checks; }
    public boolean falsePositive() { return falsePositive; }
    public void falsePositive(boolean v) { falsePositive = v; }

    /** Mau va ghi chu cua nguoi dung. */
    public Tag tag() { return tag; }

    /** Hai ket qua cung nhom khi cung mot input bi tim thay tren nhieu API. */
    public String groupKey() { return kind.id + "|" + name + "|" + title; }

    public static Draft draft(ScanKind kind, String name, String input) { return new Draft(kind, name, input); }

    /** Ban nhap, do scan dien dan roi moi chot thanh Finding. */
    public static final class Draft {
        private final ScanKind kind;
        private final String name;
        private final String input;
        private Severity severity = Severity.INFO;
        private String title = "";
        private String summary = "";
        private String marker = "";
        private Exchange normal;
        private final List<Evidence> evidence = new ArrayList<>();
        private final List<CheckNote> checks = new ArrayList<>();

        private Draft(ScanKind kind, String name, String input) {
            this.kind = kind;
            this.name = name;
            this.input = input;
        }

        public Draft severity(Severity s) { severity = s; return this; }
        public Draft title(String t) { title = t; return this; }
        public Draft summary(String s) { summary = s; return this; }
        public Draft marker(String m) { marker = m; return this; }
        public Draft normal(Exchange e) { normal = e; return this; }
        public Draft evidence(String label, Exchange e) { if (e != null) evidence.add(new Evidence(label, e)); return this; }
        public Draft good(String text) { checks.add(new CheckNote(text, true)); return this; }
        public Draft bad(String text) { checks.add(new CheckNote(text, false)); return this; }

        public ScanKind kind() { return kind; }
        public String name() { return name; }
        public String title() { return title; }

        public Finding finish(int id, ApiEntry api) { return new Finding(id, api, this); }
    }
}
