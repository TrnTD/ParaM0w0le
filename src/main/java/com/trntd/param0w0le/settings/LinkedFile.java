package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.log.EventLog;
import com.trntd.param0w0le.settings.FileState.Kind;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * File tren dia luon giong cai dat dang dung. Doc ghi o luong rieng vi o mang co the cham.
 * File bi sua o noi khac thi khong bao gio tu ghi de, cho nguoi dung chon ben nao dung.
 */
final class LinkedFile {

    /** Doi mot chut de nhieu thay doi lien nhau chi ghi mot lan. */
    private static final int WAIT_MS = 400;
    private static final int CLOSE_SECONDS = 3;
    private static final int RETRY_MS = 5_000;

    private final SettingsStore store;
    private final EventLog log;
    private ScheduledExecutorService worker;
    private boolean closed;
    private volatile FileState state = FileState.of(Kind.NONE, "");
    /** Da co mot lan ghi dang cho, khong can xep them. */
    private final AtomicBoolean waiting = new AtomicBoolean();
    private final AtomicBoolean retrying = new AtomicBoolean();
    /** Cai dat ma file phai dang co. Chi dung trong sync(). Null neu khong biet. */
    private String base;
    /** File da tung o do trong lan mo nay, nen mat thi cu tao lai. */
    private boolean known;

    LinkedFile(SettingsStore store, EventLog log) {
        this.store = store;
        this.log = log;
    }

    FileState state() { return state; }

    /** Project vua mo. Khac voi ban trong project nghia la file da bi sua o noi khac. */
    void open(String path) {
        String now = store.toJson();
        set(FileState.of(Kind.READING, path));
        run(() -> {
            base = now;
            known = false;
            sync(path, false);
        });
    }

    /** Nguoi dung vua chon file nay. */
    void pick(String path) {
        set(FileState.of(Kind.READING, path));
        run(() -> {
            base = null;
            known = true;
            sync(path, false);
        });
    }

    void drop() { set(FileState.of(Kind.NONE, "")); }

    void changed() { if (linked()) later(waiting, WAIT_MS); }

    private void later(AtomicBoolean queued, int ms) {
        if (!queued.compareAndSet(false, true)) return;
        submit(() -> {
            queued.set(false);
            sync(state.path(), false);
        }, ms);
    }

    /** Xem file co bi sua o noi khac khong, hoac thu lai lan ghi bi loi. */
    void check() { if (linked()) run(() -> sync(state.path(), false)); }

    /** Ghi cai dat dang dung vao file, du file dang co gi. */
    void overwrite() {
        String path = state.path();
        if (linked()) run(() -> sync(path, true));
    }

    /** Hoan tac viec ghi de: tra lai dung noi dung cu cua file. Cai dat phai duoc tra lai truoc khi goi. */
    void putBack(FileState old) {
        if (!linked() || old.raw() == null) return;
        run(() -> {
            if (!old.path().equals(state.path())) return;
            base = null;
            try {
                SettingsDisk.write(Path.of(old.path()), old.raw());
                sync(old.path(), false);
            } catch (IOException | RuntimeException e) {
                failed(old.path(), "write", e);
            }
        });
    }

    /** Ghi not thay doi cuoi cung roi dung. */
    void close() {
        ScheduledExecutorService w;
        synchronized (this) {
            w = closed ? null : worker;
            closed = true;
        }
        if (w == null) return;
        // lan ghi dang cho duoc chay ngay thay vi doi het gio
        w.execute(() -> sync(state.path(), false));
        w.shutdown();
        try {
            if (!w.awaitTermination(CLOSE_SECONDS, TimeUnit.SECONDS)) log.error("Couldn't finish saving settings to " + state.path() + ". They are saved in the project");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean linked() { return state.kind() != Kind.NONE; }

    private synchronized void set(FileState next) { state = next; }

    private void run(Runnable work) { submit(work, 0); }

    private synchronized void submit(Runnable work, int ms) {
        if (closed) return;
        if (worker == null) {
            ScheduledThreadPoolExecutor w = new ScheduledThreadPoolExecutor(1, Executors.defaultThreadFactory());
            w.setThreadFactory(r -> {
                Thread t = new Thread(r, "ParaM0w0le settings file");
                t.setDaemon(true);
                return t;
            });
            w.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
            worker = w;
        }
        worker.schedule(work, ms, TimeUnit.MILLISECONDS);
    }

    /** Lam cho file giong cai dat dang dung, tru khi file co thu ma nguoi dung chua thay. Goi thua cung khong sao. */
    private void sync(String path, boolean force) {
        // nguoi dung da doi sang file khac trong luc cho
        if (path.isEmpty() || !path.equals(state.path())) return;
        String doing = "read";
        try {
            Path file = Path.of(path);
            if (Files.exists(file) && !force) {
                byte[] raw = SettingsDisk.read(file);
                SettingsImport in = SettingsImport.read(store, SettingsDisk.text(raw));
                if (in.same()) {
                    saved(path, store.toJson());
                    return;
                }
                if (in.json() == null) {
                    show(new FileState(Kind.BROKEN, path, null, raw, ""));
                    return;
                }
                if (!same(base, raw)) {
                    show(new FileState(Kind.DIFFERENT, path, in, raw, ""));
                    return;
                }
            } else if (!force && !known) {
                show(FileState.of(Kind.MISSING, path));
                return;
            }
            doing = "write";
            String now = store.toJson();
            SettingsDisk.write(file, SettingsImport.write(now).getBytes(StandardCharsets.UTF_8));
            saved(path, now);
        } catch (IOException | RuntimeException e) {
            failed(path, doing, e);
        }
    }

    private static boolean same(String json, byte[] raw) {
        if (json == null) return false;
        SettingsStore was = new SettingsStore();
        was.replaceWith(json);
        return SettingsImport.read(was, SettingsDisk.text(raw)).same();
    }

    private void saved(String path, String json) {
        base = json;
        known = true;
        show(FileState.of(Kind.SAVED, path));
    }

    private void failed(String path, String doing, Exception e) {
        String why = e instanceof InvalidPathException ? "This isn't a valid path." : SettingsDisk.why(e);
        // o mang rot hay file dang bi khoa thi mot lat sau se on
        later(retrying, RETRY_MS);
        show(FileState.failed(path, "Couldn't " + doing + " the file. " + why));
    }

    /** Moi loai chuyen chi bao vao log mot lan, cho toi khi on tro lai. */
    private void show(FileState next) {
        FileState old;
        synchronized (this) {
            old = state;
            // nguoi dung vua bo hoac doi file trong luc doc
            if (!old.path().equals(next.path())) return;
            state = next;
        }
        if (old.kind() == next.kind()) return;
        switch (next.kind()) {
            case DIFFERENT -> log.warn("The settings file " + next.path() + " has other values than this project. Pick which ones to keep in the Settings tab");
            case MISSING -> log.warn("The settings file " + next.path() + " is gone. The settings saved in this project are used");
            case BROKEN -> log.warn(next.path() + " isn't a ParaM0w0le settings file, so nothing is saved there");
            case FAILED -> log.error("Settings aren't saved to " + next.path() + ". " + next.problem());
            default -> { }
        }
    }
}
