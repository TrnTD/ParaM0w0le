package com.trntd.param0w0le.settings;


/** Doc chu nguoi dung go. Sai thi noi ro duoc phep gi, khong am tham doi thanh so khac. */
public final class SettingInput {

    private SettingInput() { }

    /** Rong neu hop le. */
    public static String problem(Setting s, String text) {
        if (s.value() instanceof Boolean) return text.equals("true") || text.equals("false") ? "" : "Use true or false.";
        if (!(s.value() instanceof Integer)) return "";
        String allowed = String.format("Enter a whole number from %,d to %,d.", s.min(), s.max());
        String t = number(text);
        // qua 10 chu so thi chac chan ngoai khoang, va Long doc cung khong noi
        if (!t.matches("-?\\d{1,10}")) return allowed;
        long n = Long.parseLong(t);
        return n < s.min() || n > s.max() ? allowed : "";
    }

    /** Chu de dua vao kho cai dat. */
    public static String clean(Setting s, String text) {
        if (s.value() instanceof Integer) return number(text);
        return PathSetting.of(s) == null ? text : PathSetting.unquote(text);
    }

    /** Chap nhan 10,000 vi ParaM0w0le cung hien so nhu vay. */
    private static String number(String text) {
        String t = text.strip();
        return t.matches("-?\\d{1,3}(,\\d{3})+") ? t.replace(",", "") : t;
    }

    public static String plain(Object v) {
        if (v instanceof Boolean b) return b ? "on" : "off";
        if (v instanceof Integer n) return String.format("%,d", n);
        return String.valueOf(v).isEmpty() ? "empty" : String.valueOf(v);
    }
}
