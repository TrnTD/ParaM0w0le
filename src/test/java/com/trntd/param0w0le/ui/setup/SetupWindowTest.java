package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.UiState;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.KeyStroke;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mo cua so that bang icon cuoi dong. Cua so dat ngoai man hinh de khong lam phien nguoi dang dung may. */
class SetupWindowTest {

    private static JDialog open() {
        return Arrays.stream(Window.getWindows()).filter(w -> w instanceof JDialog d && d.isVisible() && d.getTitle().equals("Set up scans")).map(JDialog.class::cast).findFirst().orElse(null);
    }

    @Test
    void theIconOpensTheWindowAndItFollowsTheOpenApi() throws Exception {
        try (Desk d = new Desk(false)) {
            Desk.ui(() -> {
                SetupWindow.last = new Rectangle(-20_000, -20_000, 1180, 640);
                try (Hand h = new Hand(d.tab, 1860, 980)) {
                    Tick.of(d.tab);
                    h.settle();
                    JList<?> grid = Desk.find(d.tab, JList.class, x -> x.isShowing());
                    Rectangle r = grid.getCellBounds(3, 3);
                    // bam vao mep phai cua o, khong can trung hinh
                    h.click(grid, new Point(grid.getWidth() - 12, r.y + 4), 0, () -> Tick.of(d.tab));
                    JDialog w = open();
                    assertNotNull(w);
                    assertNotNull(Desk.find(w, javax.swing.JTextArea.class, t -> t.getText().contains(d.state.api().req().target())));
                    var before = d.state.api();
                    Rectangle next = grid.getCellBounds(5, 5);
                    h.click(grid, new Point(200, next.y + 4), 0, () -> Tick.of(d.tab));
                    Tick.of(d.tab);
                    assertTrue(d.state.api() != before);
                    assertSame(w, open());
                    assertNotNull(Desk.find(w, javax.swing.JTextArea.class, t -> t.getText().contains(d.state.api().req().target())));
                    d.state.go(UiState.View.LOGGER);
                    h.settle();
                }
            });
            Desk.ui(() -> { });
            Desk.ui(() -> assertEquals(null, open()));
        }
    }

    /** API chua chon scan thi nut dau trong cot Run mo cua so nay, vi chua co gi de chay. */
    @Test
    void theRunButtonOpensItWhenNoScansAreChosen() throws Exception {
        try (Desk d = new Desk(false)) {
            Desk.ui(() -> {
                SetupWindow.last = new Rectangle(-20_000, -20_000, 1180, 640);
                try (Hand h = new Hand(d.tab, 1860, 980)) {
                    Tick.of(d.tab);
                    h.settle();
                    // lan dau bang chua biet be rong that nen cot nam sai cho
                    Tick.of(d.tab);
                    h.settle();
                    JList<?> grid = Desk.find(d.tab, JList.class, x -> x.isShowing());
                    Rectangle r = grid.getCellBounds(5, 5);
                    var before = d.state.api();
                    h.click(grid, new Point(grid.getWidth() - 100, r.y + 18), 0, () -> Tick.of(d.tab));
                    assertNotNull(open());
                    assertTrue(d.state.api() != before);
                    assertTrue(d.state.api().jobs().isEmpty());
                    d.state.go(UiState.View.LOGGER);
                    h.settle();
                }
            });
            Desk.ui(() -> { });
        }
    }

    @Test
    void escapeClosesIt() throws Exception {
        try (Desk d = new Desk(false)) {
            Desk.ui(() -> {
                SetupWindow.last = new Rectangle(-20_000, -20_000, 1180, 640);
                try (Hand h = new Hand(d.tab, 1860, 980)) {
                    Tick.of(d.tab);
                    h.settle();
                    java.awt.Component b = Desk.button(d.tab, "Set up scans");
                    h.click(b, Hand.middle(b), 0, () -> Tick.of(d.tab));
                    JDialog w = open();
                    assertNotNull(w);
                    w.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke("ESCAPE")).actionPerformed(null);
                    assertEquals(null, open());
                    assertEquals(JComponent.WHEN_IN_FOCUSED_WINDOW, w.getRootPane().getConditionForKeyStroke(KeyStroke.getKeyStroke("ESCAPE")));
                    assertTrue(!d.state.setupOpen);
                }
            });
        }
    }
}
