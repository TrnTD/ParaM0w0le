package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.net.Req;

import java.util.Map;
import java.util.WeakHashMap;

/** Request dang sua do ma chua luu, moi API mot ban. Sang API khac roi quay lai thi van con. */
public final class Drafts {

    /** was: request goc luc bat dau sua. Request goc da doi thi ban do nay khong con dung nua. */
    private record Draft(Req was, byte[] typed) { }

    private final Map<ApiEntry, Draft> all = new WeakHashMap<>();

    /** typed = null: khong con gi dang sua. */
    public void put(ApiEntry a, byte[] typed) { if (typed == null) all.remove(a); else all.put(a, new Draft(a.req(), typed)); }

    /** Null neu API nay khong co gi dang sua. */
    public byte[] of(ApiEntry a) {
        Draft d = all.get(a);
        return d == null || d.was != a.req() ? null : d.typed;
    }
}
