package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.util.Text;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;

import static com.trntd.param0w0le.support.FakeSite.json;
import static com.trntd.param0w0le.support.FakeSite.page;
import static com.trntd.param0w0le.support.FakeSite.param;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckScansTest {

    private static List<String> titles(List<Finding> f) { return f.stream().map(Finding::title).sorted().toList(); }

    private static String html(String body) { return page(200, "text/html", body); }

    /** Response in lai param q dung nhu nhan duoc. */
    private static String echo(Req r) {
        String raw = "";
        for (String p : r.query().split("&")) if (p.startsWith("q=")) raw = p.substring(2);
        return html("You searched for " + raw);
    }

    @Test
    void unkeyedParam() {
        FakeSite site = new FakeSite(CheckScansTest::echo).cachedBy(r -> r.target().replaceAll("([?&])q=[^&]*", "$1"));
        Lab lab = new Lab(site);
        assertEquals(List.of("Cache ignores this param"), titles(lab.run(Lab.get("/s?q=a"), ScanKind.UNKEYED)), lab.dump());
    }

    @Test
    void unkeyedQueryString() {
        FakeSite site = new FakeSite(CheckScansTest::echo).cachedBy(Req::path);
        Lab lab = new Lab(site).set("include origin in cachebusters", false).set("include via in cachebusters", false);
        // da co san tra loi goc, neu khong trang se vao cache truoc khi kiem tra
        Exchange known = new Exchange(Lab.get("/s?q=a"), Resp.parse(html("old"), 20));
        assertEquals(List.of("Cache ignores the query string"), titles(lab.run(known, ScanKind.UNKEYED)), lab.dump());
    }

    @Test
    void properCacheIsClean() {
        FakeSite site = new FakeSite(CheckScansTest::echo).cachedBy(r -> r.method() + r.target() + r.body());
        Lab lab = new Lab(site);
        assertEquals(List.of(), titles(lab.run(Lab.get("/s?q=a"), ScanKind.UNKEYED, ScanKind.FAT_GET, ScanKind.NORMALISED_PARAM,
                ScanKind.NORMALISED_PATH, ScanKind.RAILS, ScanKind.PORT, ScanKind.TRANSFORM)), lab.dump());
    }

    @Test
    void fatGet() {
        FakeSite site = new FakeSite(r -> {
            String q = param(r.body(), "q");
            return html("Results for " + (q == null ? param(r.query(), "q") : q));
        }).cachedBy(Req::target);
        Lab lab = new Lab(site);
        assertEquals(List.of("Cache ignores the body of GET requests"), titles(lab.run(Lab.get("/s?q=a"), ScanKind.FAT_GET)), lab.dump());
    }

    @Test
    void normalisedParamAndPath() {
        FakeSite site = new FakeSite(r -> r.path().contains("%3f") ? page(404, "text/html", "gone") : echo(r)).cachedBy(r -> Text.decodeUrl(r.target()));
        Lab lab = new Lab(site);
        assertEquals(List.of("Cache decodes param values", "Cache decodes the path"),
                titles(lab.run(Lab.get("/s?q=a"), ScanKind.NORMALISED_PARAM, ScanKind.NORMALISED_PATH)), lab.dump());
    }

    @Test
    void railsCloaking() {
        FakeSite site = new FakeSite(r -> {
            String last = "";
            for (String p : r.query().split("[&;]")) if (p.startsWith("q=")) last = p.substring(2);
            return html("Results for " + last);
        }).cachedBy(r -> r.target().replaceAll("&utm_content=[^&]*", ""));
        Lab lab = new Lab(site);
        assertEquals(List.of("Param can be hidden from the cache"), titles(lab.run(Lab.get("/s?q=a"), ScanKind.RAILS)), lab.dump());
    }

    @Test
    void unkeyedPort() {
        FakeSite site = new FakeSite(r -> html("<a href=\"https://" + r.header("Host") + "/\">")).cachedBy(Req::target);
        Lab lab = new Lab(site);
        assertEquals(List.of("Cache ignores the port in Host"), titles(lab.run(Lab.get("/"), ScanKind.PORT)), lab.dump());
    }

    @Test
    void unicodeNormalisation() {
        FakeSite site = new FakeSite(r -> {
            String q = new String(String.valueOf(param(r.query(), "q")).getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
            return html("Hi " + Normalizer.normalize(q, Normalizer.Form.NFKC));
        });
        Lab lab = new Lab(site);
        assertEquals(List.of("Decodes circled letters"), titles(lab.run(Lab.get("/s?q=a"), ScanKind.TRANSFORM)), lab.dump());
    }

    @Test
    void sqlStyleInjection() {
        FakeSite site = new FakeSite(r -> {
            String q = String.valueOf(param(r.query(), "q"));
            return q.replace("''", "").contains("'") ? page(500, "text/html", "oops") : html("ok");
        });
        Lab lab = new Lab(site);
        List<Finding> found = lab.run(Lab.get("/s?q=a"), ScanKind.INJECTION);
        assertTrue(titles(found).contains("Possible injection: doubled apostrophe"), lab.dump());
        assertTrue(found.stream().allMatch(f -> f.name().equals("q")));
    }

    @Test
    void injectionInJsonKeepsTheBodyValid() {
        FakeSite site = new FakeSite(r -> com.trntd.param0w0le.util.Json.parse(r.body()) == null ? page(400, "text/plain", "bad json") : json("{\"ok\":1}"));
        Lab lab = new Lab(site);
        assertEquals(List.of(), titles(lab.run(Lab.post("/x", "application/json", "{\"a\":\"b\",\"n\":5}"), ScanKind.INJECTION)), lab.dump());
    }

    @Test
    void firewallIsNotAnInjection() {
        FakeSite site = new FakeSite(r -> r.target().contains("%27z%27z") ? page(403, "text/html", "blocked") : html("ok"));
        Lab lab = new Lab(site);
        assertEquals(List.of(), titles(lab.run(Lab.get("/s?q=a"), ScanKind.INJECTION)), lab.dump());
    }

    @Test
    void slowInjection() {
        FakeSite site = new FakeSite(r -> html("ok")).slowedBy(r -> String.valueOf(param(r.query(), "q")).contains("&amp;") ? 200.0 : 0.0);
        Lab lab = new Lab(site);
        assertEquals(List.of("Possible injection: XML entity"), titles(lab.run(Lab.get("/s?q=a"), ScanKind.INJECTION)), lab.dump());
    }

    @Test
    void headerMutation() {
        FakeSite site = new FakeSite(r -> {
            for (String l : r.headerLines()) {
                if (l.equals("Content-Length: z")) return page(400, "text/plain", "front end says no");
                if (l.equals("Content-Length : z")) return page(502, "text/plain", "backend says no");
            }
            return html("fine");
        });
        Lab lab = new Lab(site);
        List<Finding> found = lab.run(Lab.get("/"), ScanKind.MUTATION);
        assertEquals(List.of("colonPreSpace"), found.stream().map(Finding::name).toList(), lab.dump());
    }

    @Test
    void routingAndInternalHost() {
        FakeSite site = new FakeSite(r -> {
            String host = r.header("Host");
            boolean through = r.service().host().equals("www.shop.test");
            if (!through) return null;
            if (host.equals("www.shop.test")) return html("shop");
            if (host.equals("jenkins.shop.test")) return page(200, "text/html", "<title>Jenkins</title>");
            return host.endsWith(".shop.test") ? page(502, "text/html", "can't resolve") : page(403, "text/html", "unknown host");
        });
        Lab lab = new Lab(site).set("overlong-detection", true).set("subdomains-generic", "").set("deep-scan", true);
        List<Finding> found = lab.run(Lab.get("/"), ScanKind.SSRF_EXPLOIT);
        assertEquals(List.of("jenkins.shop.test"), found.stream().map(Finding::name).toList(), lab.dump());
        assertEquals("Reaches an internal host", found.get(0).title());

        Lab route = new Lab(site);
        assertEquals("Routes any subdomain", route.run(Lab.get("/"), ScanKind.SSRF).get(0).title(), route.dump());
    }

    @Test
    void measuresHeaderRewriting() {
        FakeSite site = new FakeSite(r -> {
            int size = 0;
            for (String l : r.headerLines()) size += l.length() + (l.startsWith("x-host") ? 9 : 0);
            return size > 8_000 ? page(431, "text/plain", "too big") : html("x" + (r.header("x-host") != null ? r.header("x-host") : ""));
        });
        Lab lab = new Lab(site).words("x-host").set("force bucketsize", 1);
        List<Finding> found = lab.run(Lab.get("/"), ScanKind.HEADER);
        assertTrue(found.stream().flatMap(f -> f.checks().stream()).anyMatch(n -> n.text().equals("The front end makes this header 9 bytes longer")),
                found.stream().map(f -> f.name() + f.checks()).toList() + lab.dump());
    }
}
