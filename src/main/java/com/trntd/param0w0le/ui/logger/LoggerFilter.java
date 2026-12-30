package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Dieu kien loc. query viet thuong. inMessages thi tim ca trong request va response.
 * status: 2 la 2xx, ..., 0 la khong co tra loi, -1 la tat ca. apiId = 0, kind = null va host rong la tat ca.
 */
record LoggerFilter(String query, boolean inMessages, ScanKind kind, int status, int apiId, String host,
                    TagFilter tag) implements Predicate<LoggedRequest> {

    static final LoggerFilter ALL = new LoggerFilter("", false, null, -1, 0, "", TagFilter.ANY);

    /** Phai doc noi dung tung tin nhan tu dia, nen khong duoc chay tren luong giao dien. */
    boolean slow() { return inMessages && !query.isEmpty(); }

    /** Co dieu kien nao dang bat, khong ke inMessages vi mot minh no khong loc gi. */
    boolean active() { return !query.isEmpty() || kind != null || status >= 0 || apiId != 0 || !host.isEmpty() || tag != TagFilter.ANY; }

    /** Doi mau hoac ghi chu co the lam mot dong hien ra hay bien mat. */
    boolean readsTags() { return !query.isEmpty() || tag != TagFilter.ANY; }

    @Override
    public boolean test(LoggedRequest r) {
        return (apiId == 0 || r.apiId() == apiId)
                && (kind == null || r.kind() == kind)
                && (status < 0 || r.status() / 100 == status)
                && (host.isEmpty() || r.host().equalsIgnoreCase(host))
                && tag.test().test(r.tag())
                && (query.isEmpty() || (r.method() + " " + r.host() + r.target() + " " + r.api() + " " + r.tag().note()).toLowerCase(Locale.ROOT).contains(query)
                || inMessages && inside(r));
    }

    private boolean inside(LoggedRequest r) {
        Exchange e = r.raw().read();
        return has(e.req().text()) || has(e.resp().head()) || has(e.resp().body());
    }

    /** Tin nhan luu moi byte mot ky tu, phai doc lai theo UTF-8 thi moi tim duoc chu co dau. */
    private boolean has(String raw) {
        return new String(raw.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8).toLowerCase(Locale.ROOT).contains(query);
    }
}
