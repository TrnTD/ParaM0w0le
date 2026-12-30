package com.trntd.param0w0le.ui.kit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Do tuong phan theo WCAG: chu nao tren nen nao cung phai tu 4.5 tro len, ca hai giao dien. */
public class ToneTest {

    private static final double ENOUGH = 4.5;

    @AfterEach
    void light() { Palette.dark(false); }

    private static double part(int v) {
        double c = v / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double light(Color c) { return 0.2126 * part(c.getRed()) + 0.7152 * part(c.getGreen()) + 0.0722 * part(c.getBlue()); }

    public static double contrast(Color a, Color b) {
        double x = light(a) + 0.05;
        double y = light(b) + 0.05;
        return Math.max(x, y) / Math.min(x, y);
    }

    private static void check(List<String> bad, String what, Color text, Color back) {
        double c = contrast(text, back);
        if (c < ENOUGH) bad.add(String.format("%s %s: %.2f", Palette.now().isDark() ? "dark" : "light", what, c));
    }

    @Test
    void everyToneCanBeReadInEveryState() {
        assertEquals(21, contrast(Color.BLACK, Color.WHITE), 0.01);
        List<String> bad = new ArrayList<>();
        for (boolean dark : new boolean[]{false, true}) {
            Palette.dark(dark);
            Palette p = Palette.now();
            for (Tone t : Tone.values()) {
                check(bad, t + " on a button", t.strong(), Tone.PLAIN.tint(false));
                check(bad, t + " on a button, hover", t.strong(), Tone.PLAIN.tint(true));
                check(bad, t + " on its tint", t.strong(), t.tint(false));
                check(bad, t + " on its tint, hover", t.strong(), t.tint(true));
                check(bad, t + " solid", t.onStrong(), t.solid());
                check(bad, t + " solid, hover", t.onStrong(), t.solidHover());
                check(bad, t + " strong as a fill", t.onStrong(), t.strong());
                for (Color back : List.of(p.bg(), p.panel(), p.wash())) check(bad, t + " as plain text", t.strong(), back);
            }
        }
        assertEquals(List.of(), bad);
    }

    @Test
    void thePaletteCanBeRead() {
        List<String> bad = new ArrayList<>();
        for (boolean dark : new boolean[]{false, true}) {
            Palette.dark(dark);
            Palette p = Palette.now();
            for (Color back : List.of(p.bg(), p.panel(), p.raise(), p.wash())) {
                check(bad, "ink", p.ink(), back);
                check(bad, "soft", p.soft(), back);
                check(bad, "accent", p.accent(), back);
                check(bad, "ok", p.ok(), back);
                check(bad, "warn", p.warn(), back);
                check(bad, "bad", p.bad(), back);
            }
            check(bad, "level that is off", p.soft(), Tone.PLAIN.tint(true));
            check(bad, "current row in a picker", Tone.ROSE.strong(), Tone.PLAIN.tint(true));
            check(bad, "search field in use", p.ink(), Tone.ROSE.faded());
            // hai bang mau phai la mot
            assertEquals(Tone.ROSE.strong(), p.accent());
            assertEquals(Tone.GREEN.strong(), p.ok());
            assertEquals(Tone.AMBER.strong(), p.warn());
            assertEquals(Tone.RED.strong(), p.bad());
        }
        assertEquals(List.of(), bad);
    }

    @Test
    void buttonsHaveNoBorderAndOnLooksDifferentFromOff() {
        FlatButton b = new FlatButton("Error", null).tone(Tone.RED);
        assertTrue(!b.isBorderPainted() && !b.isFocusPainted() && !b.isContentAreaFilled());
        Color off = b.getForeground();
        assertEquals(Tone.RED.strong(), off);
        b.on(true);
        assertEquals(Tone.RED.strong(), b.getForeground());
        assertTrue(b.getFont().isBold());
        FlatButton plain = new FlatButton("Changed only", null);
        off = plain.getForeground();
        plain.on(true);
        assertNotEquals(off, plain.getForeground());
        assertEquals(Tone.ROSE.strong(), plain.getForeground());
    }
}
