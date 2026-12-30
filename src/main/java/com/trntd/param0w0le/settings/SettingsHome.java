package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.util.Json;

/**
 * Noi luu cai dat: luon nam trong project cua Burp, va them mot file neu nguoi dung chon.
 * Luc mo thi ban trong project la ban dung, file khac di thi chi bao cho nguoi dung biet.
 */
public final class SettingsHome {

    private final SettingsStore store;
    private final Slot project;
    private final Slot link;
    private final EventLog log;
    private final LinkedFile file;
    private final OldSettings old;
    private volatile String problem = "";

    /** project: cho cat cai dat. link: cho nho duong dan file. old: cai dat ban truoc de lai, chung cho moi project. */
    public SettingsHome(SettingsStore store, Slot project, Slot link, Slot old, EventLog log) {
        this.store = store;
        this.project = project;
        this.link = link;
        this.log = log;
        this.file = new LinkedFile(store, log);
        this.old = new OldSettings(store, old);
        store.onChange(this::changed);
    }

    /** Doc cai dat cua project nay. Project chua luu gi thi moi muc o mac dinh. */
    public void open() {
        String saved = project.get();
        if (saved != null && Json.parse(saved) == null) log.warn("Couldn't read the settings saved in this project, so they are at their defaults");
        store.load(saved);
        String path = link.get();
        if (path != null && !path.isEmpty()) file.open(path);
    }

    private void changed() {
        saveInProject();
        file.changed();
    }

    /** Nhieu luong co the doi cai dat, nen phai ghi lan luot, khong thi ban cu de len ban moi. */
    private synchronized void saveInProject() { keep(project, store.toJson()); }

    private void keep(Slot slot, String text) {
        try {
            slot.set(text);
            problem = "";
        } catch (RuntimeException e) {
            // chi bao mot lan, lan doi sau se thu lai
            if (problem.isEmpty()) log.error("Couldn't save settings in the project: " + SettingsDisk.why(e));
            problem = SettingsDisk.why(e);
        }
    }

    /** Vi sao khong luu duoc vao project, rong neu on. */
    public String problem() { return problem; }

    public FileState file() { return file.state(); }

    public OldSettings old() { return old; }

    /** Tu nay luu ca vao file nay. File da co cai dat khac thi khong ghi de, xem file(). */
    public void saveTo(String path) {
        keep(link, path);
        file.pick(path);
    }

    /** File van con tren dia, chi khong luu vao do nua. */
    public void stopSavingToFile() {
        keep(link, null);
        file.drop();
    }

    /** Nguoi dung vua mo tab: xem file co bi sua o noi khac khong. */
    public void checkFile() { file.check(); }

    public void overwriteFile() { file.overwrite(); }

    /** Hoan tac overwriteFile(). was: trang thai truoc khi ghi de. */
    public void putFileBack(FileState was) { file.putBack(was); }

    public void close() { file.close(); }
}
