package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Cac API dang duoc tick. Nho theo so, nen xoa API roi hoan tac thi van con tick. */
public final class Ticked {

    private Set<Integer> ids = new LinkedHashSet<>();

    public boolean has(ApiEntry a) { return ids.contains(a.id()); }

    public void set(ApiEntry a, boolean on) { if (on) ids.add(a.id()); else ids.remove(a.id()); }

    public void set(Collection<ApiEntry> which, boolean on) { which.forEach(a -> set(a, on)); }

    /** Theo thu tu cua danh sach dua vao. */
    public List<ApiEntry> of(Collection<ApiEntry> all) { return ids.isEmpty() ? List.of() : all.stream().filter(this::has).toList(); }

    /** Theo thu tu nguoi dung tick. */
    public List<ApiEntry> inOrder(Collection<ApiEntry> all) {
        if (ids.isEmpty()) return List.of();
        Map<Integer, ApiEntry> by = new HashMap<>();
        for (ApiEntry a : all) by.put(a.id(), a);
        return ids.stream().map(by::get).filter(Objects::nonNull).toList();
    }

    public void clear() { ids = new LinkedHashSet<>(); }

    public Set<Integer> save() { return new LinkedHashSet<>(ids); }

    public void restore(Set<Integer> was) { ids = new LinkedHashSet<>(was); }
}
