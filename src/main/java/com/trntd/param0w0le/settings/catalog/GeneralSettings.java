package com.trntd.param0w0le.settings.catalog;

import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;

import java.util.List;
import java.util.Set;

/** Toc do, chon request, bo qua request giong nhau, bao cao, Logger. */
public final class GeneralSettings {

    private GeneralSettings() { }

    public static final SettingGroup SPEED = SettingGroup.of("Speed", Set.of(),
            Setting.of("thread pool size", "Threads", 8, "Each thread scans one API at a time.").range(1, 100),
            Setting.of("max requests per second", "Max requests per second", 50, "All threads together. 0 means no limit.").range(0, 10_000).isNew(),
            Setting.of("per-thread throttle", "Delay between requests (ms)", 0, "For each thread.").range(0, 60_000),
            Setting.of("response timeout", "Longest wait for an answer (seconds)", 10, "Then the request counts as not answered. 0 uses Burp's own limit.").range(0, 600).isNew(),
            Setting.of("back off", "Slow down on 429 or 503", true, "Halves the speed when the server is overloaded.").isNew());

    static final SettingGroup HOTKEYS = SettingGroup.of("Hotkeys", Set.of(),
            Setting.of("hotkey usual scans", "Usual scans", "Ctrl+Alt+M", "Starts scanning at once.").isNew(),
            Setting.of("hotkey query", "Query params", "Ctrl+Alt+Q", "Starts scanning at once.").isNew(),
            Setting.of("hotkey header", "Headers", "Ctrl+Alt+H", "Starts scanning at once.").isNew(),
            Setting.of("hotkey cookie", "Cookies", "Ctrl+Alt+C", "Starts scanning at once.").isNew(),
            Setting.of("hotkey body", "Body params", "Ctrl+Alt+B", "Starts scanning at once.").isNew(),
            Setting.of("hotkey group", "Add to a group", "Ctrl+Alt+G", "Asks which group. Scans nothing.").isNew())
            .note("They work inside a request or response anywhere in Burp. Click a box and press the new keys. The same keys are used in every project.");

    static final SettingGroup FILTER = SettingGroup.of("Which requests to scan", Set.of(),
            Setting.of("filter", "Request contains", "", "Leave empty for all."),
            Setting.of("resp-filter", "Response contains", "", "Leave empty for all."),
            Setting.of("mimetype-filter", "Response type contains", "", "Such as json."),
            Setting.of("filter HTTP", "HTTPS only", false, "Skips plain HTTP requests."),
            Setting.of("skip vulnerable hosts", "Stop at the first find on a host", false, "Skips the rest of that host."),
            Setting.of("infinite scan", "Repeat forever", false, "Starts over when every scan has finished."),
            Setting.of("live scan", "Scan in-scope traffic as it arrives", false,
                    "Runs your scans on every in-scope request that goes through the proxy."));

    static final SettingGroup SIMILAR = SettingGroup.of("Skip similar requests", Set.of(),
            Setting.of("use key", "Skip requests that look the same", true,
                    "Two requests look the same when everything picked below matches."),
            Setting.of("key path", "Compare the path", true, "Keep this on to scan every API.").chip("Path")
                    .was(false, "With it off, APIs that share a method, status and content type are skipped."),
            Setting.of("key method", "Compare the method", true, "GET and POST on one path count as two APIs.").chip("Method"),
            Setting.of("key status", "Compare the status code", true, "Uses the status of the original response.").chip("Status code"),
            Setting.of("key content-type", "Compare the content type", true, "Uses the type of the original response.").chip("Content type"),
            Setting.of("key server", "Compare the Server header", true, "Uses the Server header of the original response.").chip("Server header"),
            Setting.of("key input name", "Compare the param name", true, "For scans that check one param at a time.").chip("Param name"),
            Setting.of("key header names", "Compare response header names", false, "Compares names only, not values.").chip("Response header names"));

    static final SettingGroup REPORT = SettingGroup.of("Reporting", Set.of(),
            Setting.of("skip flagged hosts", "Report each host once", false, "Skips hosts that already have an issue."),
            Setting.of("flag new domains", "Mark hosts with no earlier issues", false, "Changes the issue title."),
            Setting.of("report to organizer", "Send finds to Organizer", false, "Burp's Organizer tab."));

    static final SettingGroup LOGGER = SettingGroup.of("Logger", Set.of(),
            Setting.of("log requests", "Keep every request in Logger", true, "With its response.").isNew(),
            Setting.of("log max requests", "Requests to keep", 10_000,
                    "The oldest ones are removed first. Rows with a highlight or note stay, up to half of the limit.").range(100, 200_000).isNew(),
            Setting.of("log max space", "Disk space for Logger (MB)", 1_000, "In Burp's temporary files.").range(10, 20_000).isNew());

    static final SettingGroup PROJECT = SettingGroup.of("Burp project", Set.of(),
            Setting.of("save in project", "Save APIs and finds in the Burp project", true,
                    "They come back when you open the project again. Turning this off removes what was saved. Settings are saved either way, Logger never is.").isNew());

    public static List<SettingGroup> groups() { return List.of(SPEED, HOTKEYS, FILTER, SIMILAR, REPORT, LOGGER, PROJECT); }
}
