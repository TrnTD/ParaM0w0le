package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Mot dong trong bang API: dong ten nhom, roi toi cac API cua nhom do. */
sealed interface ApiLine {

    /** Dong mo dau mot phan. group = null la phan "Not in a group". apis: cac API dang hien cua phan nay, ke ca khi thu gon. */
    record Head(ApiGroup group, List<ApiEntry> apis, boolean folded, boolean first) implements ApiLine {

        Object key() { return group == null ? TableMemory.REST : group; }
    }

    /** number: so thu tu trong nhom, 0 neu khong o nhom nao. of: so API cua nhom. last: dong cuoi cua phan, khong ve duong ke. */
    record One(ApiEntry api, ApiGroup group, int number, int of, boolean last) implements ApiLine { }

    /** Cho tha de lay API ra khoi nhom, chi co trong luc dang keo ma chua co phan "Not in a group". */
    record Drop() implements ApiLine { }

    /**
     * shown: cac API qua duoc bo loc, da xep theo cot dang chon. byOrder: trong nhom thi xep theo thu tu chay.
     * Nhom khong co API nao qua duoc bo loc thi an, nhung nhom trong thi luon hien de con keo API vao.
     */
    static List<ApiLine> of(List<ApiEntry> shown, Groups book, List<ApiGroup> groups, boolean byOrder, Set<Object> folded) {
        List<ApiLine> out = new ArrayList<>();
        List<ApiEntry> rest = new ArrayList<>(shown);
        for (ApiGroup g : groups) {
            List<ApiEntry> all = book.members(g);
            List<ApiEntry> in = new ArrayList<>(shown.stream().filter(all::contains).toList());
            if (byOrder) in.sort(Comparator.comparingInt(all::indexOf));
            rest.removeAll(in);
            if (!in.isEmpty() || all.isEmpty()) section(out, new Head(g, in, folded.contains(g), out.isEmpty()), all);
        }
        if (groups.isEmpty()) rest.forEach(a -> out.add(new One(a, null, 0, 0, false)));
        else if (!rest.isEmpty()) section(out, new Head(null, rest, folded.contains(TableMemory.REST), out.isEmpty()), List.of());
        return out;
    }

    private static void section(List<ApiLine> out, Head head, List<ApiEntry> all) {
        out.add(head);
        if (head.folded) return;
        for (int i = 0; i < head.apis.size(); i++) {
            ApiEntry a = head.apis.get(i);
            out.add(new One(a, head.group, all.indexOf(a) + 1, all.size(), i == head.apis.size() - 1));
        }
    }
}
