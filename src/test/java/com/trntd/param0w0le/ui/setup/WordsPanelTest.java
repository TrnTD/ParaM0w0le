package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.scan.guess.OwnNames;
import com.trntd.param0w0le.scan.guess.WordList.Word;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.kit.WrapText;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Xem va them bot ten se thu, bam nhu nguoi dung va co nhip cap nhat xen giua. */
class WordsPanelTest {

    private interface Work { void with(Desk d, Hand h, WordsPanel p, ApiEntry a) throws Exception; }

    /** API GET /v2/orders?page=1 voi danh sach co san that. */
    private static void on(ScanKind kind, Work w) throws Exception {
        try (Desk d = new Desk(false, kind)) {
            d.lab.set("use basic wordlist", true).set("use custom wordlist", false);
            Desk.ui(() -> {
                ApiEntry a = d.apis.get(0);
                WordsPanel p = new WordsPanel(d.state, new Setup(d.state, q -> true), a, kind);
                try (Hand h = new Hand(p, 860, 560)) {
                    w.with(d, h, p, a);
                }
            });
        }
    }

    private static void press(Hand h, WordsPanel p, String text) {
        AbstractButton b = Desk.find(p, AbstractButton.class, x -> text.equals(x.getText()));
        assertNotNull(b, text);
        h.click(b, Hand.middle(b), 0, p::refresh);
        p.refresh();
    }

    private static void pick(Hand h, WordsPanel p, String name) {
        p.search.setText(name);
        int row = names(p).indexOf(name);
        assertTrue(row >= 0, name);
        h.click(p.table, Hand.row(p.table, row, 0), 0, p::refresh);
    }

    private static List<String> names(WordsPanel p) { return p.table.rows().stream().map(Word::name).toList(); }

    private static Word word(WordsPanel p, String name) { return p.table.rows().stream().filter(w -> w.name().equals(name)).findFirst().orElseThrow(); }

    private static boolean says(WordsPanel p, String text) { return Desk.find(p, WrapText.class, t -> t.isVisible() && t.getText().contains(text)) != null; }

    @Test
    void showsTheBuiltInListWithoutSendingAnything() throws Exception {
        on(ScanKind.QUERY, (d, h, p, a) -> {
            assertTrue(p.table.rows().size() > 6_000, p.table.rows().size() + " names");
            assertEquals("Core wordlist", word(p, "debug").from());
            assertFalse(names(p).contains("page"), "already in the request");
            assertTrue(says(p, "Names from the response join when the scan starts"));
            assertEquals(0, d.lab.engine.requests().size());
        });
    }

    @Test
    void addsNamesOnlyToThisScanOfThisApi() throws Exception {
        on(ScanKind.QUERY, (d, h, p, a) -> {
            p.box.setText("zz_first, zz_second debug page");
            press(h, p, "Add");
            assertEquals(List.of("zz_first", "zz_second"), names(p).subList(0, 2), "tried first");
            assertEquals("Added by you", word(p, "zz_first").from());
            assertTrue(says(p, "debug is already in the list. page is never tried"));
            assertEquals("", p.box.getText());
            assertEquals("zz_first zz_second", d.lab.settings.value(a, ScanKind.QUERY, OwnNames.ADD));
            assertEquals("", d.lab.settings.value(a, ScanKind.HEADER, OwnNames.ADD));
            assertEquals("", d.lab.settings.value(d.apis.get(1), ScanKind.QUERY, OwnNames.ADD));
            press(h, p, "Undo");
            assertFalse(names(p).contains("zz_first"));
        });
    }

    @Test
    void skippedNamesStayInPlaceAndCanBePutBack() throws Exception {
        on(ScanKind.QUERY, (d, h, p, a) -> {
            int at = names(p).indexOf("debug");
            pick(h, p, "debug");
            press(h, p, "Skip");
            assertTrue(word(p, "debug").skipped());
            assertTrue(says(p, "1 skipped"));
            p.search.setText("");
            assertEquals(at, names(p).indexOf("debug"));
            pick(h, p, "debug");
            press(h, p, "Put back");
            assertFalse(word(p, "debug").skipped());
            assertEquals("", d.lab.settings.value(a, ScanKind.QUERY, OwnNames.SKIP));
            pick(h, p, "debug");
            press(h, p, "Skip");
            p.box.setText("debug");
            press(h, p, "Add");
            assertFalse(word(p, "debug").skipped(), "adding a skipped name puts it back");
        });
    }

    @Test
    void aNameAddedByMistakeGoesAwayCompletely() throws Exception {
        on(ScanKind.QUERY, (d, h, p, a) -> {
            p.box.setText("zz_typo");
            press(h, p, "Add");
            pick(h, p, "zz_typo");
            press(h, p, "Skip");
            p.search.setText("");
            assertFalse(names(p).contains("zz_typo"));
            assertEquals("", d.lab.settings.value(a, ScanKind.QUERY, OwnNames.SKIP));
        });
    }

    @Test
    void headersIgnoreCase() throws Exception {
        on(ScanKind.HEADER, (d, h, p, a) -> {
            p.box.setText("X-Zz-Mine");
            press(h, p, "Add");
            assertEquals("x-zz-mine", names(p).get(0));
            d.lab.settings.set(List.of(a), ScanKind.HEADER, OwnNames.SKIP, "X-Forwarded-Host");
            p.refresh();
            assertTrue(word(p, "x-forwarded-host").skipped());
            pick(h, p, "x-forwarded-host");
            press(h, p, "Put back");
            assertFalse(word(p, "x-forwarded-host").skipped());
        });
    }

    /** Chon het roi bo phai xong ngay, khong lam khung giao dien. */
    @Test
    void skippingEverythingIsQuick() throws Exception {
        on(ScanKind.QUERY, (d, h, p, a) -> {
            long start = System.nanoTime();
            Desk.key(p.table, "control A");
            Desk.key(p.table, "DELETE");
            assertTrue(p.table.rows().stream().allMatch(Word::skipped));
            Desk.key(p.table, "DELETE");
            assertTrue(p.table.rows().stream().noneMatch(Word::skipped));
            long ms = (System.nanoTime() - start) / 1_000_000;
            assertTrue(ms < 3_000, ms + " ms");
        });
    }

    /** File cua nguoi dung doc o luong khac, xong thi tu hien. */
    @Test
    void readsYourOwnWordlistInTheBackground() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            WordsPanel[] p = new WordsPanel[1];
            Desk.ui(() -> p[0] = new WordsPanel(d.state, new Setup(d.state, q -> true), d.apis.get(0), ScanKind.QUERY));
            Desk.until(() -> names(p[0]).contains("isAdmin"));
            Desk.ui(() -> assertEquals("Your own wordlist", word(p[0], "isAdmin").from()));
        }
    }

    @Test
    void theButtonIsThereForGuessScansAndNeedsOneApi() throws Exception {
        try (Desk d = new Desk(false, ScanKind.QUERY)) {
            Desk.ui(() -> {
                d.state.select(d.apis.get(0));
                d.state.kind = ScanKind.QUERY;
                KindSettings k = new KindSettings(d.state, new Setup(d.state, q -> true));
                k.refresh();
                AbstractButton b = Desk.button(k, "See the names");
                assertTrue(b.isVisible() && b.isEnabled());
                d.state.ticked.set(d.apis.subList(0, 2), true);
                k.refresh();
                assertFalse(b.isEnabled());
                d.state.kind = ScanKind.values()[ScanKind.values().length - 1];
                k.refresh();
                assertEquals(d.state.kind.guesses(), b.isVisible());
            });
        }
    }
}
