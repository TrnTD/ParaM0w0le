package com.trntd.param0w0le.log;

import java.util.List;

/** Nhat ky ma giao dien doc dan tung phan. */
public interface Journal<T extends Numbered> {

    /**
     * edit tang moi khi co dong bi bo hoac duoc tra lai, khong tang khi chi them dong moi o cuoi.
     * all chi co khi edit da doi so voi lan doc truoc, con lai la null va chi can doc added.
     */
    record Changes<T>(int edit, List<T> added, List<T> all) { }

    /** Nhung dong moi hon id nay. edit la so nhan duoc o lan doc truoc. */
    Changes<T> since(int id, int edit);
}
