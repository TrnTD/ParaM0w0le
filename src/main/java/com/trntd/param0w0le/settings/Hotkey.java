package com.trntd.param0w0le.settings;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cac phim tat trong khung request cua Burp. Moi phim la mot muc cai dat, de trong la tat. */
public enum Hotkey {
    USUAL("hotkey usual scans", "Usual scans"),
    QUERY("hotkey query", "Query params"),
    HEADER("hotkey header", "Headers"),
    COOKIE("hotkey cookie", "Cookies"),
    BODY("hotkey body", "Body params"),
    GROUP("hotkey group", "Add to a group");

    private static final Pattern KEYS = Pattern.compile("(?:(CTRL)\\+)?(?:(ALT)\\+)?(?:(SHIFT)\\+)?([A-Z0-9])");
    /** Di voi rieng Ctrl thi cac phim nay la chep, dan, cat, chon het, hoan tac, lam lai. */
    private static final String EDITING = "ACVXYZ";

    public final String key;
    public final String label;

    Hotkey(String key, String label) {
        this.key = key;
        this.label = label;
    }

    /** Null neu muc nay khong phai phim tat. */
    public static Hotkey of(Setting s) {
        for (Hotkey h : values()) if (h.key.equals(s.key())) return h;
        return null;
    }

    /** Phim dang chon, dung cach viet cua Burp. Rong neu tat, null neu ban luu ghi sai. */
    public String keys(Options o) {
        return clean(switch (this) {
            case USUAL -> o.text("hotkey usual scans");
            case QUERY -> o.text("hotkey query");
            case HEADER -> o.text("hotkey header");
            case COOKIE -> o.text("hotkey cookie");
            case BODY -> o.text("hotkey body");
            case GROUP -> o.text("hotkey group");
        });
    }

    /** "ctrl + alt + q" thanh "Ctrl+Alt+Q". Null neu khong phai mot to hop phim dung duoc. */
    static String clean(String text) {
        String t = text.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        if (t.isEmpty()) return "";
        Matcher m = KEYS.matcher(t);
        if (!m.matches() || m.group(1) == null && m.group(2) == null) return null;
        return (m.group(1) == null ? "" : "Ctrl+") + (m.group(2) == null ? "" : "Alt+") + (m.group(3) == null ? "" : "Shift+") + m.group(4);
    }

    /** Vi sao khong dung duoc phim nay cho viec nay, rong neu duoc. */
    public String problem(String text, Options o) {
        String keys = clean(text);
        if (keys == null) return "Hold Ctrl or Alt and press a letter or a number, for example Ctrl+Alt+Q.";
        if (keys.isEmpty()) return "";
        if (keys.length() == 6 && keys.startsWith("Ctrl+") && EDITING.indexOf(keys.charAt(5)) >= 0) return keys + " is needed for editing text.";
        for (Hotkey h : values()) if (h != this && keys.equals(h.keys(o))) return keys + " is already used for " + h.label + ".";
        return "";
    }
}
