package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.ui.kit.LongPicker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** O loc theo API, dung chung cho moi tab. Gia tri la so cua API, EVERY hoac SELECTED. */
public final class ApiPicker extends LongPicker<Integer> {

    public static final int EVERY = 0;
    /** API dang chon ben tab APIs, tu doi theo khi nguoi dung chon API khac. */
    public static final int SELECTED = -1;

    private final UiState state;
    private final boolean follows;

    /** follows: co them muc "Selected API". */
    public ApiPicker(UiState state, boolean follows, Runnable onChange) {
        super("Every API", EVERY, id -> label(state, id), onChange);
        this.state = state;
        this.follows = follows;
    }

    private static String label(UiState state, int id) {
        if (id == SELECTED) return "Selected API";
        ApiEntry a = state.engine.api(id);
        return a == null ? "Deleted API" : many(state) ? a.label() + "  (" + a.req().service().host() + ")" : a.label();
    }

    private static boolean many(UiState state) { return state.engine.apis().stream().map(a -> a.req().service().host()).distinct().limit(2).count() > 1; }

    /** So API can loc: 0 la khong loc, -1 la chon "Selected API" ma chua co API nao. */
    public int apiId() {
        if (value() != SELECTED) return value();
        return state.api() == null ? -1 : state.api().id();
    }

    @Override
    protected String hint(Integer id) { return id == SELECTED && state.api() != null ? "Selected API: " + state.api().label() : super.hint(id); }

    /** Goi moi lan ve lai. True neu API dang loc da bi xoa va bo loc vua ve "Every API". */
    public boolean refresh(Collection<ApiEntry> from) {
        List<Integer> next = new ArrayList<>(from.stream()
                .sorted(Comparator.comparing((ApiEntry a) -> a.req().service().host()).thenComparing(a -> a.req().path()).thenComparing(a -> a.req().method()))
                .map(ApiEntry::id).toList());
        if (follows) next.add(0, SELECTED);
        if (!next.equals(items())) items(next);
        boolean gone = value() > 0 && state.engine.api(value()) == null;
        // chon lai de chu tren nut doi theo khi them host thu hai
        pick(gone ? EVERY : value());
        return gone;
    }
}
