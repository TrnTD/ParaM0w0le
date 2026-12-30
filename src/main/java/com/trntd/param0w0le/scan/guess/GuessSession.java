package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.diff.Confirmer;
import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.followup.FoundInput;
import com.trntd.param0w0le.scan.followup.FollowUp;
import com.trntd.param0w0le.scan.mutate.HeaderMutation;
import com.trntd.param0w0le.scan.mutate.MutationProbe;
import com.trntd.param0w0le.scan.mutate.MutationScan;
import com.trntd.param0w0le.settings.Options;
import com.trntd.param0w0le.util.Rand;
import com.trntd.param0w0le.util.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mot lan do ten tren mot API. Gui nhieu ten trong mot request; response khac binh thuong
 * thi chia doi nhom de tim ra dung ten gay ra khac biet.
 */
final class GuessSession {

    private final ScanContext c;
    private final Options o;
    private final Prober prober;
    private final Confirmer confirmer;
    private final FollowUp followUp;
    private final WordSource words;
    private final KnownNames known;
    private final Set<String> queued = new HashSet<>();
    private final List<HeaderMutation> mutations = new ArrayList<>();
    private int batchSize = 1;
    private Profile normal;
    private NameBatches batches;
    private StoredInputWatch stored;
    private final LateNames late;

    GuessSession(ScanContext c, InputType type) {
        this.c = c;
        this.o = c.options();
        this.prober = new Prober(c, type);
        this.confirmer = new Confirmer(o);
        this.followUp = new FollowUp(c, prober, confirmer);
        this.words = new WordSource(c, type);
        this.known = new KnownNames(c.base(), o, c.memory(), type);
        this.late = new LateNames(c, prober, this::test);
        mutations.add(null);
    }

    void run() {
        findMutations();
        normal = baseline();
        batchSize = new BatchSizer(c, prober).find(normal);
        for (int i = 1; i < Math.min(8, batchSize); i += 3) normal.add(prober.probe(randomNames(i), null));

        String only = c.job().onlyName();
        List<String> all = only.isEmpty() ? words.all() : new ArrayList<>(List.of(only.split(Finding.BETWEEN)));
        if (only.isEmpty()) all.removeIf(known::contains);
        queued.addAll(all);
        batches = new NameBatches(batchSize);
        batches.add(all);
        stored = new StoredInputWatch(batchSize * 3, prober.marker(), o.text("canary"));
        c.job().addNames(all);
        c.info("Started " + c.job().kind().label + ": " + Text.plural(all.size(), "name") + ", up to " + batchSize + " per request");
        if (o.on("carpet bomb")) c.warn("Blind mode is on, so nothing will be reported");

        while (true) {
            NameBatches.Batch b = batches.next();
            if (b == null && late.any()) {
                late.run();
                continue;
            }
            if (b == null) {
                if (!o.on("bruteforce") || !only.isEmpty()) {
                    // nhom cuoi cung khong co request nao theo sau, nen hoi them mot lan xem gia tri co bi luu khong
                    watchStored(prober.probe(Rand.text(6)), List.of());
                    return;
                }
                add(words.prepare(words.brute(batchSize)));
                continue;
            }
            List<String> names = new ArrayList<>(b.names());
            if (only.isEmpty()) names.removeIf(known::contains);
            if (!names.isEmpty() && !test(names, prober.quickWait())) late.put(names);
            if (b.fresh()) c.job().addTested(b.names().size());
        }
    }

    private void findMutations() {
        if (prober.type() != InputType.HEADER || !o.on("identify smuggle mutations")) return;
        for (MutationProbe.Hit h : new MutationProbe(c).find(() -> { })) {
            mutations.add(h.mutation());
            MutationScan.report(c, h);
        }
    }

    /** Chan dung response binh thuong, dung ten ngau nhien chac chan khong ton tai. */
    private Profile baseline() {
        Profile p = prober.probe(Rand.text(6)).copy();
        for (int i = 0; i < o.number("baseline size"); i++) p.add(prober.probe(Rand.text(Math.min(32, (i + 1) * (i + 1)))));
        prober.learnSpeed(p);
        if (batchSize > 1) p.add(prober.probe(List.of(Rand.text(6), Rand.text(12)), null));
        return p;
    }

    private static List<String> randomNames(int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(Rand.text(12));
        return out;
    }

    private void add(List<String> names) {
        List<String> fresh = names.stream().filter(n -> !known.contains(n) && queued.add(n)).toList();
        batches.add(fresh);
        c.job().addNames(fresh);
    }

    /** False neu server khong tra loi, luc do chua biet gi ve cac ten nay. */
    private boolean test(List<String> names, long wait) {
        for (HeaderMutation m : mutations) {
            Profile guess = prober.once(names, m, wait);
            if (!guess.answered() && !o.on("carpet bomb")) return false;
            watchStored(guess, names);
            stored.sent(names);
            if (o.on("carpet bomb") || normal.accepts(guess)) continue;

            Profile again = prober.once(names, m, wait);
            Profile decoy = prober.once(names.stream().map(KeyPath::decoy).toList(), m, wait);
            if (!again.answered() || !decoy.answered()) return false;
            watchStored(decoy, List.of());
            // ten co gia tri rieng chi so trong lan nay, khong lam hong chan dung chung
            boolean special = names.stream().anyMatch(n -> n.contains("~"));
            Profile local = special ? normal.copy() : normal;
            local.add(decoy);
            if (local.accepts(again)) {
                c.debug("Didn't happen again: " + summary(names));
                normal.add(guess);
                continue;
            }
            if (names.size() > 1) {
                c.debug("Something in " + Text.plural(names.size(), "name") + " changes the response, narrowing down");
                batches.split(names);
                return true;
            }
            if (confirm(names.get(0), local, guess, decoy, m)) return true;
        }
        return true;
    }

    private boolean confirm(String name, Profile local, Profile guess, Profile decoy, HeaderMutation m) {
        if (looksLikeFirewall(name, local, m)) return false;
        Confirmer.Result r = confirmer.confirm(local, () -> prober.probe(List.of(name), m),
                () -> prober.probe(List.of(KeyPath.decoy(name)), m));
        if (r == null) {
            c.debug("Couldn't confirm " + Marker.nameOf(name));
            return false;
        }
        known.add(name);
        c.info("Found " + Marker.nameOf(name) + ", running follow-up checks");
        followUp.run(new FoundInput(name, m, r, guess, decoy));
        normal = baseline();
        if (o.on("dynamic keyload")) {
            List<String> more = new ArrayList<>(KeyExtractor.fromResponse(guess.first().resp()));
            more.addAll(KeyExtractor.words(guess.first().resp().text()));
            add(words.prepare(more));
        }
        return true;
    }

    /** Tuong lua hay chan cac ten nhu exec. Neu "eval" cung gay ra dung phan ung do thi day khong phai input that. */
    private boolean looksLikeFirewall(String name, Profile local, HeaderMutation m) {
        String plain = Marker.nameOf(name);
        if (plain.equals("eval") || !Wordlists.set(Wordlists.WAF).contains(plain)) return false;
        boolean unique = confirmer.confirm(local, () -> prober.probe(List.of(name), m), () -> prober.probe(List.of("eval"), m)) != null;
        if (!unique) c.debug("Ignored " + plain + ", a firewall reacts to it");
        return !unique;
    }

    private void watchStored(Profile p, List<String> current) {
        String name = stored.check(p, current, known);
        if (name == null) return;
        known.add(name);
        String mark = prober.marker().fingerprint(name);
        c.report(c.draft(Marker.nameOf(name), prober.type().label).severity(Severity.HIGH)
                .title("Value is stored")
                .summary("The server remembers the value you send and shows it in later responses to other requests.")
                .marker(mark)
                .good("The value appears in a response to a request that didn't contain it")
                .evidence("Later request", p.first()));
        normal = baseline();
    }

    private static String summary(List<String> names) {
        String s = String.join(", ", names.subList(0, Math.min(5, names.size())));
        return names.size() > 5 ? s + " and " + (names.size() - 5) + " more" : s;
    }
}
