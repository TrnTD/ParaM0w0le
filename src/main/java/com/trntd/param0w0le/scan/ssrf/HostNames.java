package com.trntd.param0w0le.scan.ssrf;

import java.util.Set;

/** Xu ly ten mien. */
public final class HostNames {

    static final String SLOT = "$inject";
    private static final int MAX_LABEL = 63;

    /** Phan dung truoc duoi quoc gia, vi du co.uk, com.vn. Danh sach rut gon, khong day du nhu Public Suffix List. */
    private static final Set<String> SECOND = Set.of("co", "com", "org", "net", "gov", "edu", "ac", "or", "ne", "go",
            "gob", "gouv", "mil", "nic", "info", "biz", "ltd", "plc", "sch", "nhs", "police");

    private HostNames() { }

    /** Ten mien chinh, vi du api.shop.com.vn thanh shop.com.vn. Null neu la dia chi IP hoac ten mot nhan. */
    public static String registrable(String host) {
        if (host.matches("[0-9.]+") || host.contains(":")) return null;
        String[] p = host.split("\\.");
        if (p.length < 2) return null;
        int take = p.length > 2 && p[p.length - 1].length() == 2 && SECOND.contains(p[p.length - 2]) ? 3 : 2;
        return String.join(".", java.util.Arrays.copyOfRange(p, p.length - take, p.length));
    }

    /** Vi sao khong the chay tren host nay, rong neu duoc. */
    public static String problem(String host) {
        if (!host.matches("[a-zA-Z0-9._-]+") || registrable(host) == null) return "Needs a domain name, not an IP address";
        return host.endsWith(".mil") ? "Military domains are never scanned" : "";
    }

    /** Lam nhan dau tien dai dung gioi han DNS, hoac dai qua mot ky tu. */
    static String pad(String host, boolean tooLong) {
        int label = host.split("\\.")[0].length();
        return "a".repeat(Math.max(0, MAX_LABEL - label) + (tooLong ? 1 : 0)) + host;
    }

    /** Doi mot chu cai de ten mien khong con khop voi target. */
    static String wrong(String template) {
        int i = 0;
        while (template.startsWith(SLOT, i) || template.charAt(i) == '.') i += template.charAt(i) == '.' ? 1 : SLOT.length();
        char other = template.charAt(i) == 'z' ? 'y' : 'z';
        return template.substring(0, i) + other + template.substring(i + 1);
    }
}
