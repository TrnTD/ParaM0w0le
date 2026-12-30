package com.trntd.param0w0le.settings.catalog;

import com.trntd.param0w0le.settings.Setting;
import com.trntd.param0w0le.settings.SettingGroup;

import java.util.List;
import java.util.Set;

/** Cai dat tac dong len luu luong khac cua Burp. */
final class TrafficSettings {

    private TrafficSettings() { }

    private static final SettingGroup MINING = SettingGroup.of("Automatic mining", Set.of(),
            Setting.of("enable auto-mine", "Guess on proxy traffic", false, "Guesses inputs by itself as you browse in-scope sites."),
            Setting.of("auto-mine params", "Guess params", false, "Used only when guessing on proxy traffic is on."),
            Setting.of("auto-mine headers", "Guess headers", false, "Used only when guessing on proxy traffic is on."),
            Setting.of("auto-mine cookies", "Guess cookies", false, "Used only when guessing on proxy traffic is on."));

    private static final SettingGroup OTHER = SettingGroup.of("Other Burp traffic", Set.of(),
            Setting.of("Add 'fcbz' cachebuster", "Add a fixed cache buster", false,
                    "Adds fcbz=1 to every Burp request, so your manual tests don't reach other users."),
            Setting.of("Add dynamic cachebuster", "Add a changing cache buster", false,
                    "Makes every Burp request unique, so you never see a cached page."));

    static List<SettingGroup> groups() { return List.of(MINING, OTHER); }
}
