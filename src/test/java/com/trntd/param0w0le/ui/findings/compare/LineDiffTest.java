package com.trntd.param0w0le.ui.findings.compare;

import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.FakeSite;
import com.trntd.param0w0le.support.Lab;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LineDiffTest {

    private static String show(String a, String b) {
        return LineDiff.of(a, b).stream().map(l -> l.mark() + l.text()).collect(Collectors.joining("|"));
    }

    private static Exchange json(String body) { return new Exchange(Lab.get("/"), Resp.parse(FakeSite.json(body), 12)); }

    @Test
    void showsChangedLinesWithAFewAround() { assertEquals(" c| d|-e|+E| f| g", show("a\nb\nc\nd\ne\nf\ng\nh", "a\nb\nc\nd\nE\nf\ng\nh")); }

    @Test
    void marksTheGapBetweenTwoChanges() {
        assertEquals("-1| a| b| …| e| f|+2", show("1\na\nb\nc\nd\ne\nf", "a\nb\nc\nd\ne\nf\n2"));
    }

    @Test
    void equalTextsHaveNoDifference() { assertTrue(LineDiff.of("a\nb", "a\nb").isEmpty()); }

    @Test
    void emptySideIsAllAddedOrRemoved() {
        assertEquals("+a|+b", show("", "a\nb"));
        assertEquals("-a|-b", show("a\nb", ""));
    }

    /** Bo dong "+" phai ra ban truoc, bo dong "-" phai ra ban sau. */
    @Test
    void anyDifferenceCanBeReplayed() {
        Random r = new Random(5);
        for (int n = 0; n < 300; n++) {
            // tu ngan nen khong co doan giong nhau dai de bi luoc bot
            List<String> a = r.ints(r.nextInt(6), 0, 3).mapToObj(String::valueOf).toList();
            List<String> b = r.ints(r.nextInt(6), 0, 3).mapToObj(String::valueOf).toList();
            List<LineDiff.Line> d = LineDiff.of(String.join("\n", a), String.join("\n", b));
            if (d.isEmpty() || d.stream().anyMatch(l -> l.text().equals("…"))) continue;
            List<String> before = d.stream().filter(l -> l.mark() != '+').map(LineDiff.Line::text).toList();
            List<String> after = d.stream().filter(l -> l.mark() != '-').map(LineDiff.Line::text).toList();
            assertTrue(String.join(",", a).contains(String.join(",", before)), a + " " + b + " " + d);
            assertTrue(String.join(",", b).contains(String.join(",", after)), a + " " + b + " " + d);
        }
    }

    @Test
    void bigPagesStayQuickAndExact() {
        List<String> a = new ArrayList<>(IntStream.range(0, 20_000).mapToObj(i -> "row " + i).toList());
        List<String> b = new ArrayList<>(a);
        b.set(50, "changed");
        b.add(19_000, "added");
        String one = String.join("\n", a);
        assertTimeout(Duration.ofSeconds(2), () -> assertEquals(3, LineDiff.of(one, String.join("\n", b)).stream().filter(l -> l.mark() != ' ').count()));
        String other = IntStream.range(0, 20_000).mapToObj(i -> "other " + i).collect(Collectors.joining("\n"));
        assertTimeout(Duration.ofSeconds(2), () -> assertEquals(40_000, LineDiff.of(one, other).size()));
    }

    @Test
    void oneLineJsonIsSplitSoTheChangeIsVisible() {
        String items = IntStream.range(0, 400).mapToObj(i -> "\"key" + i + "\":" + i).collect(Collectors.joining(","));
        Comparison c = Comparison.of(json("{" + items + "}"), json("{" + items.replace("\"key200\":200", "\"key200\":\"zwrtxqva\"") + "}"));
        assertTrue(c.split());
        assertEquals(1, c.changes().size());
        assertEquals(List.of("\"key200\":200,", "\"key200\":\"zwrtxqva\","), c.lines().stream().filter(l -> l.mark() != ' ').map(LineDiff.Line::text).toList());
    }

    /** Mot ben ngan hon nguong mot chut, ben kia dai hon mot chut: van phai thay dung mot cho khac. */
    @Test
    void lineJustOverTheLimitIsNotAllDifferent() {
        String items = IntStream.range(0, 24).mapToObj(i -> "\"name" + i + "\":" + i).collect(Collectors.joining(","));
        String shorter = "{" + items + "}";
        assertTrue(shorter.length() < 300 && shorter.length() > 240, "" + shorter.length());
        Comparison c = Comparison.of(json(shorter), json(shorter.replace("\"name5\":5", "\"name5\":5,\"debug\":\"" + "x".repeat(80) + "\"")));
        assertEquals(1, c.lines().stream().filter(l -> l.mark() != ' ').count(), c.toString());
    }

    @Test
    void tellsWhereEachChangeStarts() {
        Comparison c = Comparison.of(json("a\nb\nc\nd\ne\nf\ng\nh\ni"), json("A\nb\nc\nd\ne\nf\ng\nh\nI"));
        assertEquals(2, c.changes().size());
        assertFalse(c.cut());
        for (int at : c.changes()) assertTrue(c.lines().get(at).mark() != ' ');
    }

    @Test
    void hugeDifferencesAreCutForTheScreen() {
        String a = IntStream.range(0, 9_000).mapToObj(i -> "a" + i).collect(Collectors.joining("\n"));
        Comparison c = Comparison.of(json(a), json(a.replace('a', 'b')));
        assertTrue(c.cut());
        assertEquals(3_000, c.lines().size());
    }
}
