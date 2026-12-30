package com.trntd.param0w0le.scan.guess;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.Memory;
import com.trntd.param0w0le.settings.Options;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Xem truoc cac ten mot scan se thu tren mot API, dung thu tu, khong gui request nao. */
public final class WordList {

    /** from: ten nay lay tu dau, rong neu khong danh sach nao co. yours: nguoi dung tu them. skipped: nguoi dung bao bo qua. */
    public record Word(String name, String from, boolean yours, boolean skipped) {

        /** Chi co vi nguoi dung them vao, bo phan them di la het. */
        public boolean onlyYours() { return from.equals(WordSource.YOURS); }
    }

    private final WordSource source;
    private final KnownNames known;
    private final List<Word> words;
    private final Map<String, Word> byName = new HashMap<>();
    private String problem = "";

    public WordList(ApiEntry api, ScanKind kind, Options o, Memory memory) {
        InputType type = InputType.of(kind, api.req());
        source = new WordSource(api, o, memory, type, p -> problem = p, null);
        known = new KnownNames(api.req(), o, memory, type);
        Set<String> yours = new HashSet<>(clean(OwnNames.added(o)));
        Map<String, Word> out = new LinkedHashMap<>();
        source.sources().forEach((entry, from) -> {
            String name = Marker.nameOf(entry);
            boolean skipped = known.skips(name);
            if (skipped || !known.contains(entry)) out.putIfAbsent(name, new Word(name, from, yours.contains(name), skipped));
        });
        out.values().forEach(w -> byName.putIfAbsent(known.fold(w.name()), w));
        // ten bi bo ma khong danh sach nao co van phai hien, de con dua lai duoc
        for (String s : OwnNames.skipped(o)) {
            Word w = new Word(s, "", false, true);
            if (byName.putIfAbsent(known.fold(s), w) == null) out.put(s, w);
        }
        words = List.copyOf(out.values());
    }

    public List<Word> words() { return words; }

    /** Null neu ten nay khong co trong danh sach. */
    public Word find(String name) { return byName.get(known.fold(name)); }

    /** Vi sao co danh sach khong doc duoc, rong neu doc duoc het. */
    public String problem() { return problem; }

    /** Ten nhu luc gui di, vi du header thi viet thuong. */
    public List<String> clean(Collection<String> names) { return source.prepare(names).stream().map(Marker::nameOf).distinct().toList(); }

    /** Ten khong bao gio duoc thu: da co trong request hoac qua quen thuoc. */
    public boolean known(String name) { return known.contains(name); }

    /** Hai ten viet khac nhau ma la mot thi ra cung mot chu. Header khong phan biet chu hoa. */
    public String fold(String name) { return known.fold(name); }
}
