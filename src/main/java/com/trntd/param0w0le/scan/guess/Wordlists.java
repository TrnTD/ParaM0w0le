package com.trntd.param0w0le.scan.guess;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Doc cac danh sach tu dong goi san trong jar, va file cua nguoi dung. */
public final class Wordlists {

    public static final String PARAMS = "params";
    public static final String HEADERS = "headers";
    public static final String FUNCTIONS = "functions";
    public static final String WORDS = "words";
    public static final String ASSETNOTE = "assetnote-params";
    public static final String SUBDOMAINS = "fierce-subdomains";
    static final String WAF = "wafparams";
    static final String BORING = "boring_headers";

    private static final Map<String, List<String>> CACHE = new ConcurrentHashMap<>();

    private Wordlists() { }

    public static List<String> builtIn(String name) { return CACHE.computeIfAbsent(name, Wordlists::read); }

    static Set<String> set(String name) { return new HashSet<>(builtIn(name)); }

    private static List<String> read(String name) {
        try (InputStream in = Wordlists.class.getResourceAsStream("/wordlists/" + name)) {
            if (in == null) throw new IllegalStateException("Missing wordlist " + name);
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<String> file(String path) throws IOException {
        try (var lines = Files.lines(Path.of(path), StandardCharsets.ISO_8859_1)) {
            return lines.map(String::strip).filter(s -> !s.isEmpty()).toList();
        }
    }
}
