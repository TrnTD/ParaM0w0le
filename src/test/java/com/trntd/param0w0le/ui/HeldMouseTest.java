package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.AWTEventListenerProxy;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeldMouseTest {

    private long now = 1_000;
    private int released;

    private void with(java.util.function.BiConsumer<HeldMouse, Hand> test, boolean outside) throws Exception {
        Desk.ui(() -> {
            JPanel tab = new JPanel(new GridLayout());
            JPanel other = new JPanel(new GridLayout());
            (outside ? other : tab).add(new JButton("x"));
            JPanel all = new JPanel(new GridLayout(1, 2));
            all.add(tab);
            all.add(other);
            HeldMouse m = new HeldMouse(tab, () -> released++, () -> now);
            try (Hand h = new Hand(all, 200, 100)) {
                JButton b = (JButton) (outside ? other : tab).getComponent(0);
                h.press(b, Hand.middle(b));
                test.accept(m, h);
            } finally {
                m.close();
            }
        });
        // viec sau khi tha nam trong hang doi su kien
        Desk.ui(() -> { });
    }

    @Test
    void heldFromPressToReleaseThenOneRefresh() throws Exception {
        with((m, h) -> {
            assertTrue(m.held());
            now += HeldMouse.FORGET_MS - 1;
            assertTrue(m.held());
            h.release();
            assertFalse(m.held());
            assertEquals(0, released, "not before the table has seen the release");
        }, false);
        assertEquals(1, released);
    }

    @Test
    void pressOutsideTheTabDoesNotCount() throws Exception {
        with((m, h) -> {
            assertFalse(m.held());
            h.release();
        }, true);
        assertEquals(0, released);
    }

    @Test
    void aMissedReleaseIsNoticedWhenTheMouseMovesOrAfterAWhile() throws Exception {
        with((m, h) -> {
            h.move();
            assertFalse(m.held());
        }, false);
        assertEquals(1, released);
        with((m, h) -> {
            now += HeldMouse.FORGET_MS + 1;
            assertFalse(m.held());
        }, false);
    }

    private static long left() {
        return Arrays.stream(Toolkit.getDefaultToolkit().getAWTEventListeners())
                .filter(l -> l instanceof AWTEventListenerProxy p && p.getListener() instanceof HeldMouse).count();
    }

    @Test
    void closingTheTabLeavesNothingInBurp() throws Exception {
        long before = left();
        try (Desk d = new Desk(false)) {
            assertEquals(before + 1, left(), d.tab.getName());
        }
        assertEquals(before, left());
    }
}
