package com.trntd.param0w0le.settings.catalog;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.trntd.param0w0le.model.ScanKind.*;

/** Cai dat cua cac scan do ten an. */
final class GuessSettings {

    private GuessSettings() { }

    static final Set<ScanKind> GUESS = EnumSet.of(QUERY, HEADER, COOKIE, BODY);
    private static final Set<ScanKind> COMPARE = EnumSet.of(QUERY, HEADER, COOKIE, BODY, INJECTION);

    private static final SettingGroup WORDS = SettingGroup.of("Wordlists", GUESS,
            Setting.of("use basic wordlist", "Core wordlist", true, "The curated Param Miner list."),
            Setting.of("use bonus wordlist", "General wordlist", false, "PHP functions and common words. Much larger."),
            Setting.of("use assetnote params", "Assetnote wordlist", false, "29,993 params collected by Assetnote."),
            Setting.of("use custom wordlist", "Your own wordlist", false, "Uses the file below."),
            Setting.of("custom wordlist path", "Path to your wordlist", "", "One word per line.")
                    .was("/usr/share/dict/words", ""),
            Setting.of("names to add", "Also try these names", "", "Tried first. Put a space or a comma between names.").isNew(),
            Setting.of("names to skip", "Skip these names", "", "Never tried, whichever list they come from.").isNew(),
            Setting.of("request", "Words from the request", true, "Names already in the request."),
            Setting.of("response-headers", "Words from response headers", true, "Words found in the headers."),
            Setting.of("response-body", "Words from the response body", true, "Words found in the page."),
            Setting.of("learn observed words", "Learn from browsing", false, "From every response through the proxy."),
            Setting.of("dynamic keyload", "Learn while scanning", false, "From responses that change during the scan."),
            Setting.of("bruteforce", "Keep going with brute force", false, "Until you stop the scan."),
            Setting.of("skip boring words", "Skip well-known headers", true, "Such as Host and User-Agent.").only(HEADER),
            Setting.of("only report unique params", "Report each name once", false, "Skips names already reported on another API."));

    private static final SettingGroup SENDING = SettingGroup.of("How names are sent", GUESS,
            Setting.of("force bucketsize", "Fixed names per request", -1, "Use -1 to work it out for each API.").range(-1, 65_536),
            Setting.of("max bucketsize", "Most names per request", 65_536, "Upper limit when worked out automatically.").range(1, 65_536),
            Setting.of("max param length", "Longest name", 32, "Longer names are cut.").range(1, 1_000),
            Setting.of("canary", "Marker value", "zwrtxqva", "Sent as the value, then searched for."),
            Setting.of("force canary", "Replace the marker value", "", "Sends exactly this instead."),
            Setting.of("timeout gap", "Gap while looking for names that time out (ms)", 1_000, "They are tried last, one request at a time.").range(0, 60_000).isNew(),
            Setting.of("fuzz detect", "Send values that cause errors", false, "Characters that tend to break parsers."),
            Setting.of("carpet bomb", "Blind mode", false,
                    "Sends every name but never looks at the responses. Only useful when you watch for callbacks yourself."),
            Setting.of("auto-nest params", "Guess inside nested JSON", false, "Might not work.").only(BODY),
            Setting.of("lowercase headers", "Lowercase header names", true, "Fewer names to send.").only(HEADER),
            Setting.of("include Hyphenated-Pascal-Case headers", "Also send Capitalised-Names", false,
                    "For servers that care about case. Overrides the lowercase setting.").only(HEADER),
            Setting.of("try -_ bypass", "Also try _ instead of -", false, "Gets past some front ends.").only(HEADER),
            Setting.of("identify smuggle mutations", "Also try smuggled headers", false, "Variants that slip past the front end.").only(HEADER));

    private static final SettingGroup ACCURACY = SettingGroup.of("Accuracy", COMPARE,
            Setting.of("baseline size", "Normal responses to compare with", 4, "Raise it for pages that always change.").range(1, 100).only(QUERY, HEADER, COOKIE, BODY),
            Setting.of("confirmations", "Repeats to confirm a find", 5, "More means fewer false positives.").range(1, 1_000).only(QUERY, HEADER, COOKIE, BODY),
            Setting.of("quantitative diff keys", "Measurements to compare", "time", "Leave empty to scan faster.").only(QUERY, HEADER, COOKIE, BODY),
            Setting.of("quantitative confirmations", "Repeats to confirm a timing find", 50, "Only for measurements such as time.").range(1, 10_000).only(QUERY, HEADER, COOKIE, BODY),
            Setting.of("quantile factor", "Timing strictness", 2, "1 to 10. Higher misses less.").range(1, 10),
            Setting.of("require consistent evidence", "Ignore less reliable finds", true, "Results that didn't repeat every time.").only(QUERY, HEADER, COOKIE, BODY));

    private static final SettingGroup AFTER = SettingGroup.of("After something is found", GUESS,
            Setting.of("probe identified params", "Work out what the input expects", true, "The follow-up checks in finding details."),
            Setting.of("try cache poison", "Test for cache poisoning", true, "Whether a cached page keeps your value.")
                    .only(HEADER, COOKIE),
            Setting.of("twitchy cache poison", "Include values that aren't reflected", false, "Finds more, with more false positives.").only(HEADER, COOKIE),
            Setting.of("poison only", "Only report cache poisoning", false, "Hides everything else."),
            Setting.of("scan identified params", "Run Burp's active scan", false, "Burp Suite Professional only."),
            Setting.of("name in issue", "Put the name in the issue title", false, "For Burp's site map."),
            Setting.of("probe header transformations", "Detect header rewriting", true, "Requests padded to the server's size limit.").only(HEADER));

    private static final SettingGroup LIMITS = SettingGroup.of("Tunnels and caching", GUESS,
            Setting.of("tunnelling retry count", "Failures before giving up", 20,
                    "How many times in a row the response inside a tunnel may be missing.").range(1, 1_000).only(HEADER),
            Setting.of("abort on tunnel failure", "Give up when the tunnel fails", true, "After the limit above.").only(HEADER),
            Setting.of("skip uncacheable", "Skip responses that can't be cached", false, "When you only care about cache poisoning.").only(HEADER, COOKIE));

    static List<SettingGroup> groups() { return List.of(WORDS, SENDING, ACCURACY, AFTER, LIMITS); }
}
