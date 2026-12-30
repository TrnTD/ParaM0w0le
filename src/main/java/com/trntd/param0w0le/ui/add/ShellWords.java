package com.trntd.param0w0le.ui.add;

import java.util.ArrayList;
import java.util.List;

/**
 * Cat dong lenh thanh tung tu nhu bash, va hieu ca kieu "Copy as cURL (cmd)" cua trinh duyet tren Windows.
 * Moi lenh la mot danh sach tu, lenh cach nhau bang xuong dong, dau ; hoac &&.
 */
final class ShellWords {

    private final String s;
    private final List<List<String>> commands = new ArrayList<>();
    private List<String> words = new ArrayList<>();
    private StringBuilder word;
    private int i;

    private ShellWords(String s) { this.s = s; }

    static List<List<String>> split(String text) throws Bad {
        String t = text.replace("\r\n", "\n");
        // kieu cmd dung dau ^ de xuong dong va de giu ky tu dac biet
        boolean cmd = t.contains("^\n") || t.contains("^\"");
        return new ShellWords(cmd ? unCaret(t) : t).run();
    }

    private static String unCaret(String t) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            if (c != '^' || k + 1 == t.length()) {
                sb.append(c);
                continue;
            }
            char next = t.charAt(++k);
            sb.append(next == '\n' ? ' ' : next);
        }
        return sb.toString();
    }

    private void put(String text) {
        if (word == null) word = new StringBuilder();
        word.append(text);
    }

    private void endWord() {
        if (word != null) words.add(word.toString());
        word = null;
    }

    private void endCommand() {
        endWord();
        if (!words.isEmpty()) commands.add(words);
        words = new ArrayList<>();
    }

    private List<List<String>> run() throws Bad {
        while (i < s.length()) {
            char c = s.charAt(i++);
            switch (c) {
                case ' ', '\t' -> endWord();
                case '\n', ';' -> endCommand();
                case '&' -> {
                    // URL dan vao khong co nhay thi & van la mot phan cua URL
                    boolean inWord = word != null && i < s.length() && !Character.isWhitespace(s.charAt(i)) && s.charAt(i) != '&';
                    if (inWord) {
                        put("&");
                    } else {
                        if (i < s.length() && s.charAt(i) == '&') i++;
                        endCommand();
                    }
                }
                case '\\' -> {
                    if (i < s.length() && s.charAt(i) == '\n') i++;
                    else if (i < s.length()) put(String.valueOf(s.charAt(i++)));
                }
                case '\'' -> single();
                case '"' -> dbl();
                case '$' -> {
                    if (i < s.length() && s.charAt(i) == '\'') {
                        i++;
                        ansi();
                    } else {
                        put("$");
                    }
                }
                default -> put(String.valueOf(c));
            }
        }
        endCommand();
        return commands;
    }

    private Bad open(char quote) { return new Bad("A " + (quote == '"' ? "double" : "single") + " quote is never closed in this curl command."); }

    private void single() throws Bad {
        int end = s.indexOf('\'', i);
        if (end < 0) throw open('\'');
        put(s.substring(i, end));
        i = end + 1;
    }

    private void dbl() throws Bad {
        put("");
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') return;
            if (c != '\\' || i == s.length()) {
                put(String.valueOf(c));
                continue;
            }
            char next = s.charAt(i++);
            if (next == '\n') continue;
            // trong nhay kep, dau \ chi co tac dung truoc vai ky tu
            put("\"\\$`".indexOf(next) >= 0 ? String.valueOf(next) : "\\" + next);
        }
        throw open('"');
    }

    /** $'...' cua bash: Chrome dung kieu nay khi body co xuong dong hoac nhay don. */
    private void ansi() throws Bad {
        put("");
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '\'') return;
            if (c != '\\' || i == s.length()) {
                put(String.valueOf(c));
                continue;
            }
            char next = s.charAt(i++);
            switch (next) {
                case 'n' -> put("\n");
                case 'r' -> put("\r");
                case 't' -> put("\t");
                case 'x' -> hex(2);
                case 'u' -> hex(4);
                default -> put(String.valueOf(next));
            }
        }
        throw open('\'');
    }

    private void hex(int max) {
        int from = i;
        while (i < s.length() && i - from < max && Character.digit(s.charAt(i), 16) >= 0) i++;
        put(i == from ? "" : String.valueOf((char) Integer.parseInt(s.substring(from, i), 16)));
    }
}
