package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.kit.SearchField;
import org.junit.jupiter.api.Test;

import javax.swing.AbstractButton;
import java.awt.Component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsLayoutTest {

    private interface Work { void with(Desk d, Hand h, SettingsList l); }

    private static void on(int width, Work w) throws Exception {
        try (Desk d = new Desk(false)) {
            Desk.ui(() -> {
                d.state.go(UiState.View.SETTINGS);
                try (Hand h = new Hand(d.tab, width, 900)) {
                    Tick.of(d.tab);
                    h.settle();
                    w.with(d, h, Desk.find(d.tab, SettingsList.class, x -> x.isShowing()));
                }
            });
        }
    }

    private static long columns(SettingsList l) { return java.util.Arrays.stream(l.getComponents()).mapToInt(Component::getX).distinct().count(); }

    /** Khong cot nao de len cot khac, khong gi tran ra ngoai. */
    private static void tidy(SettingsList l) {
        Component[] all = l.getComponents();
        for (Component a : all) {
            if (!a.isVisible()) continue;
            assertTrue(a.getX() >= 0 && a.getX() + a.getWidth() <= l.getWidth() && a.getY() + a.getHeight() <= l.getHeight(), a.getBounds() + " in " + l.getSize());
            for (Component b : all) if (b != a && b.isVisible()) assertFalse(a.getBounds().intersects(b.getBounds()), a.getBounds() + " " + b.getBounds());
        }
    }

    @Test
    void theColumnsFillAWideWindowAndFoldInANarrowOne() throws Exception {
        on(1860, (d, h, l) -> {
            assertEquals(4, columns(l));
            tidy(l);
        });
        on(1024, (d, h, l) -> {
            assertEquals(2, columns(l));
            tidy(l);
        });
    }

    @Test
    void aChipChangesItsSettingAndResetPutsItBack() throws Exception {
        on(1440, (d, h, l) -> {
            SettingChips chips = Desk.find(l, SettingChips.class, x -> true);
            AbstractButton chip = Desk.find(chips, AbstractButton.class, b -> b.isVisible() && b.getText() != null && !b.getText().startsWith("Reset"));
            int before = d.lab.settings.sharedCount();
            h.click(chip, Hand.middle(chip), 0, () -> Tick.of(d.tab));
            Tick.of(d.tab);
            h.settle();
            assertNotEquals(before, d.lab.settings.sharedCount());
            AbstractButton reset = Desk.find(chips, AbstractButton.class, b -> b.getText() != null && b.getText().startsWith("Reset"));
            assertTrue(reset.isShowing());
            h.click(reset, Hand.middle(reset), 0, () -> Tick.of(d.tab));
            assertEquals(before, d.lab.settings.sharedCount());
        });
    }

    @Test
    void searchingLeavesOnlyWhatMatches() throws Exception {
        on(1440, (d, h, l) -> {
            int all = l.getComponentCount();
            Desk.find(d.tab, SearchField.class, s -> s.isShowing()).setText("wordlist");
            h.settle();
            assertTrue(l.getComponentCount() > 0 && l.getComponentCount() < all);
            tidy(l);
        });
    }
}
