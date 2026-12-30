package com.trntd.param0w0le.diff;

import com.trntd.param0w0le.settings.Options;

import java.util.function.Supplier;

/** Lap lai thu nghiem nhieu lan, xen ke co va khong co input, de chac chan khac biet la that. */
public final class Confirmer {

    /** with: nhom co input. without: nhom khong co input. */
    public record Result(Profile with, Profile without) { }

    private final Options options;

    public Confirmer(Options options) { this.options = options; }

    /** Tra ve null neu khong lap lai duoc. */
    public Result confirm(Profile normal, Supplier<Profile> with, Supplier<Profile> without) {
        boolean strict = options.on("require consistent evidence");
        Profile hit = with.get();
        if (normal.identical(hit)) return null;
        Profile miss = without.get().add(normal);
        if (miss.identical(hit)) return null;

        Profile hits = hit.copy();
        Profile misses = miss.copy();
        Profile lastMiss = miss;
        int rounds = options.number("confirmations");
        boolean measuredOnly = false;
        for (int i = 0; i < rounds; i++) {
            Profile h = with.get();
            hits.add(h);
            if (misses.accepts(h) || strict && Profile.blurred(misses, hits, lastMiss, h)) return null;
            // khi chi so thoi gian, giu hai nhom co kich thuoc gan bang nhau
            if (measuredOnly && misses.size() > hits.size() + 5) continue;
            lastMiss = without.get();
            misses.add(lastMiss);
            if (hits.accepts(lastMiss) || strict && Profile.blurred(misses, hits, lastMiss, h)) return null;
            if (i == rounds - 1 && !measuredOnly && Profile.onlyMeasured(misses, hits)) {
                rounds = Math.max(rounds, options.number("quantitative confirmations"));
                measuredOnly = true;
            }
        }
        lastMiss = without.get();
        misses.add(lastMiss);
        Profile h = with.get();
        hits.add(h);
        if (Profile.blurred(misses, hits, lastMiss, h) || strict && hits.accepts(lastMiss)) return null;
        if (!measuredOnly && Profile.onlyMeasured(misses, hits)) return null;
        return new Result(hits, misses);
    }
}
