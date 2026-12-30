package com.trntd.param0w0le.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.locks.LockSupport;

/** Doc va ghi file cai dat. Ghi ra file tam roi moi doi ten, nen file that khong bao gio bi ghi do dang. */
public final class SettingsDisk {

    private static final int MAX_FILE = 1_000_000;
    private static final int TRIES = 8;
    private static final long PAUSE_NS = 60_000_000;

    private SettingsDisk() { }

    /** Null neu file lon qua, chac chan khong phai file cai dat. */
    public static byte[] read(Path file) throws IOException {
        return Files.size(file) > MAX_FILE ? null : Files.readAllBytes(file);
    }

    /** File khong phai UTF-8 thi chi bi coi la sai noi dung, khong bao loi. */
    public static String text(byte[] raw) { return raw == null ? "" : new String(raw, StandardCharsets.UTF_8); }

    static void write(Path file, byte[] raw) throws IOException {
        // file la loi tat thi ghi vao file that, khong thay loi tat bang file moi
        Path to = Files.exists(file) ? file.toRealPath() : file.toAbsolutePath();
        Files.createDirectories(to.getParent());
        // moi Burp mot ten rieng, vi hai Burp co the cung ghi mot file
        Path part = to.resolveSibling(to.getFileName() + "." + ProcessHandle.current().pid() + ".tmp");
        try {
            Files.write(part, raw);
            replace(part, to);
        } finally {
            Files.deleteIfExists(part);
        }
    }

    /** Tren Windows, trinh diet virus hay trinh soan thao dang doc file thi khong thay duoc no trong choc lat. */
    private static void replace(Path part, Path to) throws IOException {
        for (int left = TRIES; ; left--) {
            try {
                Files.move(part, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AccessDeniedException e) {
                if (left <= 1) throw e;
                LockSupport.parkNanos(PAUSE_NS);
            }
        }
    }

    /** Loi cua Java thuong chi co duong dan, khong noi vi sao. */
    public static String why(Exception e) {
        if (e instanceof AccessDeniedException) return "Burp isn't allowed to use it, or another program has it open.";
        if (e instanceof NoSuchFileException) return "The file or its folder doesn't exist.";
        if (e instanceof FileSystemException f) return f.getReason() != null ? sentence(f.getReason()) : "Something else is already at " + f.getFile() + ".";
        return e.getMessage() == null ? e.getClass().getSimpleName() : sentence(e.getMessage());
    }

    private static String sentence(String text) { return text.strip().endsWith(".") ? text.strip() : text.strip() + "."; }
}
