package com.trntd.param0w0le.scan.mutate;

import java.util.Locale;
import java.util.function.UnaryOperator;

import static java.util.regex.Matcher.quoteReplacement;

/** Cac cach viet header sai chuan, lay nguyen tu Param Miner. Ap dung len ca dong "Ten: gia tri". */
public enum HeaderMutation {
    NO_SPACE("nospace", h -> h.replaceFirst(": ", ":")),
    UNDERSCORE("underscore", h -> h.replaceFirst("-", "_")),
    CR_HYPHEN("cr-hyphen", h -> h.replaceFirst("-", "\r")),
    LETTER_HYPHEN("letter-hyphen", h -> h.replaceFirst("-", "s")),
    LINE_SPACE("linePrefixSpace", h -> " " + h),
    LINE_TAB("linePrefixTab", h -> "\t" + h),
    LINE_VTAB("linePrefixVTab", h -> "\u000b" + h),
    LINE_NULL("linePrefixNull", h -> "\0" + h),
    END_NULL("lineAppendixNull", h -> h + "\0"),
    BEFORE_NULL("colonPreNull", before("\0")),
    BEFORE_SPACE("colonPreSpace", before(" ")),
    BEFORE_TAB("colonPreTab", before("\t")),
    BEFORE_VTAB("colonPreVTab", before("\u000b")),
    BEFORE_CR("colonPreCR", before("\r")),
    BEFORE_LF("colonPreLF", before("\n")),
    BEFORE_JUNK("colonPreJunk", before(" abcd")),
    AFTER_NULL("colonPostNull", after("\0")),
    AFTER_SPACE("colonPostSpace", after(" ")),
    AFTER_TAB("colonPostTab", after("\t")),
    AFTER_VTAB("colonPostVTab", after("\u000b")),
    AFTER_CR("colonPostCR", after("\r")),
    AFTER_LF("colonPostLF", after("\n")),
    AFTER_JUNK("colonPostJunk", after("abcd")),
    SINGLE_QUOTE("singleQuote", h -> h.replaceFirst(":\\s*", ": '") + "'"),
    DOUBLE_QUOTE("doubleQuote", h -> h.replaceFirst(":\\s*", ": \"") + "\""),
    UPPER("upperCase", h -> h.toUpperCase(Locale.ROOT)),
    LOWER("lowerCase", h -> h.toLowerCase(Locale.ROOT)),
    MIXED("mixedCase", HeaderMutation::mixed),
    START_LF("headerStartLF", h -> "Foo: Bar\n" + h),
    START_LF2("headerStartDoubleLF", h -> "Foo: Bar\n\n" + h),
    START_CR("headerStartCR", h -> "Foo: Bar\r" + h),
    START_CR2("headerStartDoubleCR", h -> "Foo: Bar\r\r" + h),
    END_LF("headerEndLF", h -> h + "\nFoo: Bar"),
    END_LF2("headerEndDoubleLF", h -> h + "\n\nFoo: Bar"),
    END_CR("headerEndCR", h -> h + "\rFoo: Bar"),
    END_CR2("headerEndDoubleCR", h -> h + "\r\rFoo: Bar");

    public final String id;
    private final UnaryOperator<String> change;

    HeaderMutation(String id, UnaryOperator<String> change) {
        this.id = id;
        this.change = change;
    }

    public String apply(String headerLine) { return change.apply(headerLine); }

    private static UnaryOperator<String> before(String s) { return h -> h.replaceFirst(":", quoteReplacement(s + ":")); }

    private static UnaryOperator<String> after(String s) { return h -> h.replaceFirst(":", quoteReplacement(":" + s)); }

    private static String mixed(String h) {
        StringBuilder sb = new StringBuilder(h.length());
        for (int i = 0; i < h.length(); i++) {
            sb.append(i % 2 == 0 ? Character.toLowerCase(h.charAt(i)) : Character.toUpperCase(h.charAt(i)));
        }
        return sb.toString();
    }
}
