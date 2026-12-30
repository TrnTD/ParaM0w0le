package com.trntd.param0w0le.scan;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanJob;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.model.Severity;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.util.Rand;
import com.trntd.param0w0le.util.XmlSpot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static com.trntd.param0w0le.support.FakeSite.json;
import static com.trntd.param0w0le.support.FakeSite.page;
import static com.trntd.param0w0le.support.FakeSite.param;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuessScanTest {

    private static List<String> names(List<Finding> f) { return f.stream().map(Finding::name).distinct().sorted().toList(); }

    private static String[] filler(int n, String... real) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add("word" + Rand.text(6));
        for (String r : real) out.add(out.size() / 2, r);
        return out.toArray(String[]::new);
    }

    @Test
    void findsHiddenQueryParamsAmongMany() {
        FakeSite site = new FakeSite(r -> {
            String debug = param(r.query(), "debug");
            String fields = param(r.query(), "fields");
            return json("{\"id\":1" + (debug == null ? "" : ",\"trace\":\"on\"") + (fields == null ? "" : ",\"fields\":\"" + fields + "\"") + "}");
        });
        Lab lab = new Lab(site).words(filler(3_000, "debug", "fields"));
        List<Finding> found = lab.run(Lab.get("/api/users"), ScanKind.QUERY);
        assertEquals(List.of("debug", "fields"), names(found), lab.dump());
        assertEquals("Shows up in the response", found.stream().filter(f -> f.name().equals("fields")).findFirst().orElseThrow().title());
    }

    /** Ten bi bo qua khong duoc nam trong bat ky request nao, ten them thi phai duoc thu. */
    @Test
    void neverSendsSkippedNamesAndTriesAddedOnes() {
        FakeSite site = new FakeSite(r -> json("{\"debug\":1" + (param(r.query(), "debug") == null ? "" : ",\"trace\":1") + (param(r.query(), "mine") == null ? "" : ",\"mine\":1") + "}"));
        Lab lab = new Lab(site).words(filler(200, "debug")).set("names to add", "mine").set("names to skip", "debug");
        assertEquals(List.of("mine"), names(lab.run(Lab.get("/api/users"), ScanKind.QUERY)), lab.dump());
        assertTrue(site.seen.stream().allMatch(r -> param(r.query(), "debug") == null), "debug also comes from the response");
    }

    @Test
    void findsAnXmlElementNextToTheRealOnes() {
        FakeSite site = new FakeSite(r -> r.body().matches("(?s).*<m:user><m:id>1</m:id><m:name>a</m:name>.*<m:is_admin>[^<]*</m:is_admin>.*</m:user></s:Body></s:Envelope>")
                ? page(200, "text/xml", "<ok/><role>admin</role>") : page(200, "text/xml", "<ok/>"));
        String soap = "<?xml version=\"1.0\"?><s:Envelope><!-- <x> --><s:Header/><s:Body><m:user><m:id>1</m:id><m:name>a</m:name></m:user></s:Body></s:Envelope>";
        Lab lab = new Lab(site).words(filler(300, "is_admin"));
        List<Finding> found = lab.run(Lab.post("/soap", "text/xml", soap), ScanKind.BODY);
        assertEquals(List.of("is_admin"), names(found), lab.dump());
        assertEquals("XML element", found.get(0).input());
        assertTrue(found.get(0).summary().contains("different elements"), found.get(0).summary());
        assertTrue(site.seen.stream().allMatch(r -> r.body().startsWith("<?xml") && r.body().endsWith("</s:Envelope>") || r.body().isEmpty()));
    }

    @Test
    void xmlSpotIgnoresBrokenXmlAndFallsBackToTheRoot() {
        assertEquals(null, XmlSpot.of("a=1&b=2"));
        assertEquals(null, XmlSpot.of("<a><b></a>"));
        assertEquals(null, XmlSpot.of("<a/>"));
        assertEquals(List.of("a"), XmlSpot.of("<a " + "k='v' ".repeat(50_000) + "x=\"" + "y".repeat(200_000) + "\"></a>").names());
        assertEquals(3, XmlSpot.of("<a></a>").at());
        assertEquals(List.of("a", "b"), XmlSpot.of("<a x='>'><b y=\"1\"/></a>").names());
    }

    @Test
    void reportsNothingOnAPageThatChangesByItself() {
        FakeSite site = new FakeSite(r -> page(200, "text/html", "<html>" + "ad <div>x</div>\n".repeat((int) (Math.random() * 6)) + Rand.text(9) + "</html>"));
        Lab lab = new Lab(site).words(filler(1_500));
        lab.set("baseline size", 10);
        assertEquals(List.of(), names(lab.run(Lab.get("/"), ScanKind.QUERY, ScanKind.HEADER, ScanKind.COOKIE)), lab.dump());
    }

    @Test
    void headerThatPoisonsTheCacheIsHigh() {
        FakeSite site = new FakeSite(r -> {
            String h = r.header("x-forwarded-host");
            return page(200, "text/html", "<script src=\"//" + (h == null ? "www.shop.test" : h) + "/a.js\"></script>", "X-Cache: hit");
        }).cachedBy(r -> r.target());
        Lab lab = new Lab(site).words(filler(200, "forwarded-host"));
        List<Finding> found = lab.run(Lab.get("/home"), ScanKind.HEADER);
        assertEquals(List.of("x-forwarded-host"), names(found), lab.dump());
        assertTrue(found.stream().anyMatch(f -> f.severity() == Severity.HIGH && f.title().startsWith("Poisons the cache")), lab.dump());
    }

    @Test
    void neverSendsAPoisonedRequestToTheRealPage() {
        FakeSite site = new FakeSite(r -> page(200, "text/html", "x" + r.header("x-host"), "X-Cache: hit"));
        new Lab(site).words("x-host").run(Lab.get("/home"), ScanKind.HEADER);
        assertTrue(site.seen.stream().filter(r -> r.target().equals("/home")).allMatch(r -> r.header("x-host") == null));
    }

    @Test
    void cookieThatChangesTheStatus() {
        FakeSite site = new FakeSite(r -> r.header("Cookie") != null && param(r.header("Cookie").replace("; ", "&"), "beta") != null
                ? page(302, "text/html", "", "Location: /beta") : page(200, "text/html", "hello"));
        Lab lab = new Lab(site).words(filler(100, "beta"));
        List<Finding> found = lab.run(Lab.get("/", "Cookie: sid=1"), ScanKind.COOKIE);
        assertEquals(List.of("beta"), names(found), lab.dump());
        assertEquals("Changes the status code", found.get(0).title());
    }

    @Test
    void jsonFieldAndNestedJsonField() {
        FakeSite site = new FakeSite(r -> r.body().contains("\"is_admin\":") ? json("{\"ok\":true,\"role\":\"admin\"}") : json("{\"ok\":true}"));
        Lab lab = new Lab(site).words(filler(100, "is_admin"));
        assertEquals(List.of("is_admin"), names(lab.run(Lab.post("/me", "application/json", "{\"user\":{\"name\":\"a\"}}"), ScanKind.BODY)), lab.dump());

        FakeSite nested = new FakeSite(r -> r.body().matches(".*\"user\":\\{[^}]*\"is_admin\".*") ? json("{\"ok\":true,\"role\":\"admin\"}") : json("{\"ok\":true}"));
        Lab deep = new Lab(nested).words(filler(100, "is_admin")).set("auto-nest params", true);
        assertEquals(List.of("is_admin"), names(deep.run(Lab.post("/me", "application/json", "{\"user\":{\"name\":\"a\"}}"), ScanKind.BODY)), deep.dump());
    }

    @Test
    void formAndMultipartFields() {
        FakeSite form = new FakeSite(r -> json(param(r.body(), "coupon") != null ? "{\"error\":\"bad coupon\"}" : "{\"ok\":1}"));
        Lab a = new Lab(form).words(filler(100, "coupon"));
        assertEquals(List.of("coupon"), names(a.run(Lab.post("/cart", "application/x-www-form-urlencoded", "id=1"), ScanKind.BODY)), a.dump());

        FakeSite multi = new FakeSite(r -> json(r.body().contains("name=\"coupon\"") && r.body().endsWith("--B--\r\n") ? "{\"error\":\"bad coupon\"}" : "{\"ok\":1}"));
        Lab b = new Lab(multi).words(filler(100, "coupon"));
        String body = "--B\r\nContent-Disposition: form-data; name=\"id\"\r\n\r\n1\r\n--B--\r\n";
        assertEquals(List.of("coupon"), names(b.run(Lab.post("/cart", "multipart/form-data; boundary=B", body), ScanKind.BODY)), b.dump());
    }

    @Test
    void shrinksBatchesWhenTheServerHasALengthLimit() {
        FakeSite site = new FakeSite(r -> r.target().length() > 900 ? page(414, "text/plain", "too long")
                : json(param(r.query(), "debug") != null ? "{\"a\":1,\"b\":2}" : "{\"a\":1}"));
        Lab lab = new Lab(site).words(filler(300, "debug"));
        assertEquals(List.of("debug"), names(lab.run(Lab.get("/x"), ScanKind.QUERY)), lab.dump());
    }

    @Test
    void ignoresNamesAFirewallReactsTo() {
        FakeSite site = new FakeSite(r -> r.query().matches(".*\\b(exec|eval)=.*") ? page(403, "text/plain", "no") : json("{\"a\":1}"));
        Lab lab = new Lab(site).words(filler(50, "exec"));
        assertEquals(List.of(), names(lab.run(Lab.get("/x"), ScanKind.QUERY)), lab.dump());
    }

    @Test
    void valueKeptByTheServerIsReported() {
        AtomicReference<String> last = new AtomicReference<>("none");
        FakeSite site = new FakeSite(r -> {
            String shown = last.get();
            String theme = param(r.query(), "theme");
            if (theme != null) last.set(theme);
            return json("{\"theme\":\"" + shown + "\"}");
        });
        Lab lab = new Lab(site).words(filler(60, "theme"));
        List<Finding> found = lab.run(Lab.get("/x"), ScanKind.QUERY);
        assertTrue(found.stream().anyMatch(f -> f.name().equals("theme") && f.title().equals("Value is stored")), lab.dump());
    }

    @Test
    void slowParamIsFoundByTiming() {
        FakeSite site = new FakeSite(r -> json("{\"a\":1}")).slowedBy(r -> param(r.query(), "report") != null ? 900.0 : 0.0);
        Lab lab = new Lab(site).words(filler(40, "report")).set("quantitative diff keys", "time");
        List<Finding> found = lab.run(Lab.get("/x"), ScanKind.QUERY);
        assertEquals(List.of("report"), names(found), lab.dump());
        assertEquals("Slows the response down", found.get(0).title());
    }

    @Test
    void learnsNamesFromTheTarget() {
        FakeSite site = new FakeSite(r -> json("{\"account_tier\":\"free\"" + (param(r.query(), "account_tier") != null ? ",\"x\":1" : "") + "}"));
        Lab lab = new Lab(site).words("unrelated");
        assertEquals(List.of("account_tier"), names(lab.run(Lab.get("/x"), ScanKind.QUERY)), lab.dump());
    }

    /** Server im lang voi vai ten, ten khac van phai ra ket qua va khong ton hang tram request cho. */
    @Test
    void namesThatGetNoAnswerAreSetAsideAndListedOnce() {
        Set<String> bad = Set.of("runcmd", "phpexec");
        List<Boolean> lost = new CopyOnWriteArrayList<>();
        FakeSite site = new FakeSite(r -> {
            boolean none = bad.stream().anyMatch(b -> param(r.query(), b) != null);
            lost.add(none);
            return none ? null : json("{\"a\":1" + (param(r.query(), "debug") == null ? "" : ",\"trace\":1") + "}");
        });
        List<String> words = new ArrayList<>(List.of(filler(1_000, "runcmd")));
        words.add(3, "phpexec");
        words.add("debug");
        Lab lab = new Lab(site).words(words.toArray(String[]::new)).set("timeout gap", 0).set("max bucketsize", 64);
        List<Finding> found = lab.run(Lab.get("/x"), ScanKind.QUERY);
        assertEquals(List.of("debug", "phpexec, runcmd"), names(found), lab.dump());
        Finding f = found.get(1);
        assertTrue(f.noAnswer());
        assertEquals("debug", found.get(0).name(), "the rest of the list goes first");
        assertEquals(List.of("phpexec", "runcmd"), f.names());
        assertEquals(List.of("phpexec", "runcmd"), f.evidence().stream().map(e -> e.label()).toList());
        assertEquals("1", String.valueOf(f.evidence().get(1).exchange().req().query().split("runcmd=", -1).length - 1));
        assertTrue(lost.stream().filter(x -> x).count() <= 8, "waited " + lost.stream().filter(x -> x).count() + " times");
        assertEquals(0, lab.engine.apis().get(0).jobs().get(0).lateCount());

        // kiem tra lai: van con thi khong them ket qua moi
        ScanJob again = lab.engine.recheck(f);
        lab.await();
        assertTrue(again.saw(f), lab.dump());
        assertEquals(2, lab.engine.findings().all().size());
    }

    /** Ten chi lam server cham thi van la ket qua, khong bi tinh la khong co tra loi. */
    @Test
    void aSlowNameIsNotMistakenForNoAnswer() {
        FakeSite site = new FakeSite(r -> json("{\"a\":1}")).slowedBy(r -> param(r.query(), "report") != null ? 6_000.0 : 0.0);
        Lab lab = new Lab(site).words(filler(40, "report")).set("quantitative diff keys", "time").set("timeout gap", 0);
        List<Finding> found = lab.run(Lab.get("/x"), ScanKind.QUERY);
        assertEquals(List.of("report"), names(found), lab.dump());
        assertEquals("Slows the response down", found.get(0).title());
    }

    /** Server sap han thi tam dung va cho nguoi dung, khong do cho cac ten. */
    @Test
    void aDeadServerPausesTheApiInsteadOfBlamingNames() throws Exception {
        AtomicInteger n = new AtomicInteger();
        AtomicBoolean up = new AtomicBoolean(true);
        FakeSite site = new FakeSite(r -> {
            if (n.incrementAndGet() == 40) up.set(false);
            return up.get() ? json("{\"a\":1" + (param(r.query(), "debug") == null ? "" : ",\"trace\":1") + "}") : null;
        });
        Lab lab = new Lab(site).words(filler(2_000, "debug")).set("timeout gap", 0).set("max bucketsize", 32);
        lab.engine.add(List.of(new Exchange(Lab.get("/x"), Resp.none())), List.of(ScanKind.QUERY));
        lab.engine.start();
        ApiEntry a = lab.engine.apis().get(0);
        for (int i = 0; i < 1_000 && !a.paused(); i++) Thread.sleep(5);
        assertTrue(a.paused(), lab.dump());
        assertTrue(a.pauseReason().startsWith("The server stopped answering"), a.pauseReason());
        up.set(true);
        lab.engine.pause(a, false);
        lab.await();
        assertEquals("", a.pauseReason());
        assertEquals(List.of("debug"), names(lab.engine.findings().all()), lab.dump());
    }
}
