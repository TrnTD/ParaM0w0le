package com.trntd.param0w0le.settings;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Cai dat la duong dan file: kiem tra file co that khong. */
public enum PathSetting {
    WORDLIST("custom wordlist path", "use custom wordlist"),
    SUBDOMAINS("subdomains-generic", null),
    /** Moi ten mien mot file, nen nguoi dung chon thu muc. */
    PER_DOMAIN("subdomains-specific", null);

    public static final String DOMAIN = "$domain";

    private final String key;
    private final String onlyWhen;

    PathSetting(String key, String onlyWhen) {
        this.key = key;
        this.onlyWhen = onlyWhen;
    }

    public static PathSetting of(Setting s) {
        for (PathSetting p : values()) if (p.key.equals(s.key())) return p;
        return null;
    }

    /** "Copy as path" cua Windows kem dau nhay. */
    static String unquote(String text) {
        String t = text.strip();
        return t.length() > 1 && t.startsWith("\"") && t.endsWith("\"") ? t.substring(1, t.length() - 1) : t;
    }

    /** Cong tac phai bat thi duong dan nay moi co tac dung. */
    public boolean used(Options o) { return onlyWhen == null || o.on(onlyWhen); }

    /** Dieu nguoi dung nen biet, rong neu on. Doc dia nen goi ngoai luong giao dien. */
    public String problem(String path, boolean used) {
        if (path.isBlank()) return onlyWhen != null && used ? "Your own wordlist is on, but no file is picked." : "";
        try {
            String found = this == PER_DOMAIN ? folder(path) : file(Path.of(path));
            return !found.isEmpty() || used ? found : "Turn on \"Your own wordlist\" to use this file.";
        } catch (InvalidPathException e) {
            return "This isn't a valid path.";
        } catch (IOException e) {
            return "This file can't be read.";
        }
    }

    private static String file(Path p) throws IOException {
        if (!Files.exists(p)) return "There is no file at this path.";
        if (Files.isDirectory(p)) return "This is a folder. Pick a text file.";
        if (!Files.isReadable(p)) return "This file can't be read.";
        return Files.size(p) == 0 ? "This file is empty." : "";
    }

    private static String folder(String path) throws IOException {
        if (!path.contains(DOMAIN)) return "Put $domain in the path, or every domain uses this one file.";
        Path parent = Path.of(path.substring(0, path.indexOf(DOMAIN)) + "x").getParent();
        return parent != null && !Files.isDirectory(parent) ? "There is no folder " + parent + "." : "";
    }

    /** Chon thu muc thay vi mot file. */
    public boolean folder() { return this == PER_DOMAIN; }
}
