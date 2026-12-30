package com.trntd.param0w0le.support;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.ui.BurpActions;
import com.trntd.param0w0le.ui.ExchangeViewer;

import java.awt.Component;
import java.awt.Font;
import java.util.List;

/** Trang ban hang gia co vai loi co san, va phan "Burp" gia de xem giao dien. */
public final class DemoSite {

    private DemoSite() { }

    public static final List<Req> APIS = List.of(
            Lab.get("/v2/orders?page=1"), Lab.get("/v2/search?q=shoes"), Lab.get("/v2/products?sort=price"), Lab.get("/v2/cart"),
            Lab.get("/v2/users/me"), Lab.get("/health"), Lab.get("/v2/stats?range=week"), Lab.get("/v2/reviews?product=5"),
            Lab.post("/v2/orders", "application/json", "{\"item\":5,\"note\":\"gift\"}"),
            Lab.post("/v2/auth/login", "application/x-www-form-urlencoded", "user=a&pass=b"),
            Lab.get("/v2/orders/5531").withMethod("DELETE"));

    public static FakeSite site() {
        return new FakeSite(r -> {
            if (r.path().equals("/health")) return FakeSite.json("{\n  \"status\": \"ok\"\n}");
            String debug = FakeSite.param(r.query(), "debug");
            String fwd = r.header("X-Forwarded-Host");
            StringBuilder b = new StringBuilder("{\n  \"items\": [],\n  \"total\": 0");
            if (debug != null) b.append(",\n  \"debug\": {\n    \"query\": \"select * from orders\",\n    \"ms\": 4\n  }");
            if (r.body().contains("\"isAdmin\"")) b.append(",\n  \"role\": \"admin\"");
            if (fwd != null && r.path().startsWith("/v2/orders")) b.append(",\n  \"next\": \"https://").append(fwd).append("/v2/orders?page=2\"");
            else b.append(",\n  \"next\": \"https://www.shop.test/v2/orders?page=2\"");
            return FakeSite.json(b.append("\n}").toString());
        });
    }

    public static List<Exchange> requests() { return APIS.stream().map(r -> new Exchange(r, Resp.none())).toList(); }

    public static BurpActions burp(boolean dark) {
        return new BurpActions() {
            @Override
            public void toRepeater(Exchange e, String tabName) { }

            @Override
            public void toIntruder(Exchange e) { }

            @Override
            public void toOrganizer(Exchange e) { }

            @Override
            public ExchangeViewer viewer() { return new TextViewer(); }

            @Override
            public com.trntd.param0w0le.ui.RequestEditor editor() { return new TextEditor(); }

            @Override
            public List<Seen> siteMap() {
                return java.util.stream.IntStream.range(0, 24).mapToObj(i -> Lab.get("/v2/" + (i % 5 == 0 ? "img" + i + ".png" : "page" + i)))
                        .map(r -> new Seen(r.method(), r.service().origin(), r.path(), !r.path().startsWith("/health"), () -> new Exchange(r, Resp.none()))).toList();
            }

            @Override
            public boolean dark() { return dark; }

            @Override
            public Font codeFont() { return new Font("Consolas", Font.PLAIN, 13); }

            @Override
            public Component window() { return null; }
        };
    }
}
