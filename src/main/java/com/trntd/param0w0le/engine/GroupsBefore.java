package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;

import java.util.List;

/** Cach xep nhom truoc mot viec: nhom nao, thu tu, host, ten, kieu chay. API vua xoa van con so trong nhom nen ve dung cho. */
public final class GroupsBefore {

    private record Was(ApiGroup group, String host, String name, ApiGroup.Mode mode, ApiGroup.Fail fail, List<Integer> ids) { }

    private final ScanEngine engine;
    private final GroupBook book;
    private final List<Was> was;

    GroupsBefore(ScanEngine engine, GroupBook book) {
        this.engine = engine;
        this.book = book;
        was = book.all().stream().map(g -> new Was(g, g.host(), g.name(), g.mode(), g.fail(), g.ids())).toList();
    }

    /** Tu luc nho toi gio chua co gi doi. */
    public boolean same() {
        synchronized (engine) {
            return new GroupsBefore(engine, book).was.equals(was);
        }
    }

    /** Dua ve nhu cu. API them vao sau do thi giu nguyen trong nhom cua no neu nhom do van con. */
    public void undo() {
        List<ApiEntry> all = List.copyOf(engine.apis());
        engine.groups().change(all, () -> {
            book.all().clear();
            for (Was w : was) {
                w.group.host(w.host);
                w.group.name(w.name);
                w.group.mode(w.mode);
                w.group.fail(w.fail);
                w.group.ids(w.ids);
                book.all().add(w.group);
            }
        });
    }
}
