package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.util.Rand;

/** Ten long nhau viet dang "cha:con:[0]". Phan sau dau ~ la gia tri. */
public final class KeyPath {

    private KeyPath() { }

    /** So trong [n], hoac -1 neu khong phai chi so mang. */
    public static int index(String part) {
        if (part.length() > 2 && part.startsWith("[") && part.endsWith("]")) {
            try {
                return Integer.parseInt(part.substring(1, part.length() - 1));
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    public static String last(String path) { return path.substring(path.lastIndexOf(':') + 1); }

    public static String parent(String path) {
        int c = path.lastIndexOf(':');
        return c < 0 ? "" : path.substring(0, c);
    }

    /** "a:b:c" thanh "a[b][c]" de gui trong query hoac form. */
    public static String bracketed(String path) {
        String[] parts = path.split(":", -1);
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) sb.append('[').append(parts[i]).append(']');
        return sb.toString();
    }

    /** "a[b][c]" thanh "a:b:c". */
    public static String fromBrackets(String name) {
        String n = name.replace("%5B", "[").replace("%5D", "]").replace("%5b", "[").replace("%5d", "]").replace(':', ';');
        return n.contains("[") ? n.replace("]", "").replace('[', ':') : n;
    }

    /** Ten gan giong nhung chac chan khong ton tai, dung de doi chung. */
    public static String decoy(String entry) {
        String name = Marker.nameOf(entry);
        String rest = entry.substring(name.length());
        String[] parts = name.split(":");
        for (int i = parts.length - 1; i >= 0; i--) {
            if (index(parts[i]) == -1) {
                parts[i] += Rand.text(6);
                break;
            }
        }
        return String.join(":", parts) + rest;
    }
}
