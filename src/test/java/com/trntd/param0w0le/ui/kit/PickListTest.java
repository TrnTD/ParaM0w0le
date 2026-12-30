package com.trntd.param0w0le.ui.kit;

import com.trntd.param0w0le.support.Parts;
import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PickListTest {

    private final List<String> picked = new ArrayList<>();
    private int closed;

    private PickList<String> many(String now) {
        return new PickList<>(IntStream.range(0, 40).mapToObj(i -> "/v2/a" + i).toList(), "", now, s -> s.isEmpty() ? "Every API" : s, picked::add, () -> closed++);
    }

    private static void press(javax.swing.JComponent on, String key) {
        Object name = on.getInputMap().get(javax.swing.KeyStroke.getKeyStroke(key));
        on.getActionMap().get(name).actionPerformed(new ActionEvent(on, ActionEvent.ACTION_PERFORMED, key));
    }

    @Test
    void theKeyboardAloneIsEnough() {
        PickList<String> l = many("/v2/a3");
        assertEquals("/v2/a3", l.list.getSelectedValue());
        press(l.search, "DOWN");
        press(l.search, "ENTER");
        assertEquals(List.of("/v2/a4"), picked);
        l.search.setText("A12");
        assertEquals("/v2/a12", l.list.getSelectedValue());
        press(l.search, "ENTER");
        assertEquals(List.of("/v2/a4", "/v2/a12"), picked);
        press(l.search, "ESCAPE");
        assertEquals("", l.search.getText());
        assertEquals(0, closed);
        press(l.search, "UP");
        press(l.search, "PAGE_UP");
        press(l.search, "ENTER");
        assertEquals("", picked.get(2));
        press(l.search, "ESCAPE");
        assertEquals(1, closed);
    }

    @Test
    void anEmptySearchSaysSoAndPicksNothing() {
        PickList<String> l = many("");
        WrapText text = Parts.find(l, WrapText.class, t -> true);
        assertFalse(text.getParent().isVisible());
        l.search.setText("zzz");
        assertTrue(l.empty());
        assertTrue(text.getParent().isVisible());
        press(l.search, "DOWN");
        press(l.search, "ENTER");
        assertEquals(List.of(), picked);
        l.search.setText("");
        assertFalse(text.getParent().isVisible());
        assertEquals(41, l.list.getModel().getSize());
    }

    @Test
    void theMousePicksTheRowUnderItAndNothingBelowTheLastRow() {
        PickList<String> l = new PickList<>(List.of("/a", "/b"), "", "", s -> s, picked::add, () -> closed++);
        assertNull(l.search);
        l.list.setSize(200, 400);
        Rectangle r = l.list.getCellBounds(2, 2);
        release(l, r.x + 5, r.y + 5);
        release(l, r.x + 5, r.y + r.height + 50);
        assertEquals(List.of("/b"), picked);
    }

    private static void release(PickList<String> l, int x, int y) {
        l.list.dispatchEvent(new MouseEvent(l.list, MouseEvent.MOUSE_RELEASED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
    }

    @Test
    void theListOpensAboveTheButtonWhenThereIsNoRoomBelow() {
        Rectangle screen = new Rectangle(0, 0, 1000, 800);
        Dimension box = new Dimension(300, 400);
        assertEquals(new Point(100, 134), Pop.place(new Rectangle(100, 100, 200, 30), box, screen, true));
        assertEquals(new Point(0, 134), Pop.place(new Rectangle(100, 100, 200, 30), box, screen, false));
        assertEquals(new Point(100, 296), Pop.place(new Rectangle(100, 700, 200, 30), box, screen, true));
        assertEquals(new Point(700, 296), Pop.place(new Rectangle(900, 700, 90, 30), box, screen, true));
        // tren duoi deu khong du thi van nam trong man hinh
        assertEquals(new Point(100, 0), Pop.place(new Rectangle(100, 300, 200, 30), new Dimension(300, 780), new Rectangle(0, 0, 1000, 780), true));
    }
}
