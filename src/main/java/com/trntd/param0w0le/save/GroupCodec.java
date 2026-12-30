package com.trntd.param0w0le.save;

import com.trntd.param0w0le.engine.Groups;
import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Doi cac nhom API ra chu va nguoc lai, theo dung thu tu tren man hinh. */
final class GroupCodec {

    private GroupCodec() { }

    /** Chi ghi API con trong danh sach, vi so cua API da xoa co the duoc dung lai o lan mo sau. */
    static String write(Groups groups) {
        List<Fields> out = new ArrayList<>();
        for (ApiGroup g : groups.all()) {
            List<Fields> apis = new ArrayList<>();
            for (ApiEntry a : groups.members(g)) apis.add(new Fields().put("id", a.id()));
            out.add(new Fields().put("host", g.host()).put("name", g.name()).put("mode", g.mode().name()).put("fail", g.fail().name()).put("apis", apis));
        }
        return new Fields().put("groups", out).toString();
    }

    /** known: so cua nhung API doc duoc. Khong nhom nao tu chay khi mo Burp. */
    static List<ApiGroup> read(String text, Set<Integer> known) {
        List<ApiGroup> out = new ArrayList<>();
        for (Fields f : Fields.read(text).list("groups")) {
            ApiGroup g = new ApiGroup(f.string("host"), f.string("name"));
            g.mode(pick(ApiGroup.Mode.values(), f.string("mode")));
            g.fail(pick(ApiGroup.Fail.values(), f.string("fail")));
            g.ids(f.list("apis").stream().map(a -> a.whole("id")).filter(known::contains).toList());
            if (!g.name().isBlank() && (!g.host().isBlank() || g.ids().isEmpty())) out.add(g);
        }
        return out;
    }

    /** Gia tri la thi lay muc dau. */
    private static <E extends Enum<E>> E pick(E[] all, String name) { return Arrays.stream(all).filter(e -> e.name().equals(name)).findFirst().orElse(all[0]); }
}
