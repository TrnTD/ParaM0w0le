package com.trntd.param0w0le.model;

import java.util.List;

/**
 * Mot nhom API, chay theo thu tu nguoi dung xep. ScanEngine giu khoa khi sua.
 * Nhom trong chua thuoc host nao, API dau tien vao thi nhom nhan host cua API do. Muon biet nhom nao hien o host nao thi hoi Groups.on.
 */
public final class ApiGroup {

    /** ONE: API truoc xong het scan thi API sau moi chay. */
    public enum Mode { ONE, ALL }

    /** Lam gi khi mot scan trong nhom bi loi. */
    public enum Fail { GO, STOP }

    /** Host cua lan cuoi nhom co API, rong neu chua tung co. */
    private volatile String host;
    private volatile String name;
    private volatile Mode mode = Mode.ONE;
    private volatile Fail fail = Fail.GO;
    /** So cua cac API theo thu tu chay. Giu ca so cua API vua xoa, de hoan tac thi no ve dung cho. */
    private volatile List<Integer> ids = List.of();
    /** Nguoi dung da bam Start cho ca nhom va nhom chua xong. API moi vao thi tu xep hang. */
    private volatile boolean going;
    /** API dang toi luot, 0 neu chua co. API nay duoc chay het du co ai bi keo len truoc no. */
    private volatile int turn;

    public ApiGroup(String host, String name) {
        this.host = host;
        this.name = name;
    }

    public String host() { return host; }
    public void host(String h) { host = h; }
    public String name() { return name; }
    public void name(String n) { name = n; }
    public Mode mode() { return mode; }
    public void mode(Mode m) { mode = m; }
    public Fail fail() { return fail; }
    public void fail(Fail f) { fail = f; }
    public List<Integer> ids() { return ids; }
    public void ids(List<Integer> next) { ids = List.copyOf(next); }
    public boolean going() { return going; }
    public void going(boolean v) { going = v; }
    public int turn() { return turn; }
    public void turn(int id) { turn = id; }
    public boolean has(ApiEntry a) { return ids.contains(a.id()); }
}
