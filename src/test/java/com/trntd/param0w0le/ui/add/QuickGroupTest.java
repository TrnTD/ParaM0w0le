package com.trntd.param0w0le.ui.add;

import com.trntd.param0w0le.engine.Into;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** O chon nhom nhanh: chi dung ban phim cung xong, bam chuot cung xong. */
class QuickGroupTest {

    private final ApiGroup login = new ApiGroup("https://a.test", "Login");
    private final ApiGroup orders = new ApiGroup("https://a.test", "Orders");
    private final ApiGroup cart = new ApiGroup("https://a.test", "Cart");
    private final List<Into> picked = new ArrayList<>();
    private int closed;

    private QuickGroup open(ApiGroup now) { return new QuickGroup("GET https://a.test/x", List.of(orders, login, cart), g -> 2, now, picked::add, () -> closed++); }

    private static List<String> rows(QuickGroup q) { return IntStream.range(0, q.list.getModel().getSize()).mapToObj(i -> q.list.getModel().getElementAt(i).text()).toList(); }

    @Test
    void enterAddsToTheGroupUsedLast() throws Exception {
        Desk.ui(() -> {
            QuickGroup q = open(null);
            assertEquals(List.of("Orders", "Login", "Cart", "New group"), rows(q));
            Hand.key(q.search, "ENTER");
            assertEquals(List.of(Into.group(orders)), picked);
            assertEquals(1, closed);
        });
    }

    @Test
    void typingFiltersAndArrowsMove() throws Exception {
        Desk.ui(() -> {
            QuickGroup q = open(null);
            q.search.setText("o");
            assertEquals(List.of("Orders", "Login", "New group \"o\""), rows(q));
            Hand.key(q.search, "DOWN");
            Hand.key(q.search, "ENTER");
            assertEquals(List.of(Into.group(login)), picked);
        });
    }

    @Test
    void aNewNameMakesAGroupAndEscapeAddsNothing() throws Exception {
        Desk.ui(() -> {
            QuickGroup q = open(null);
            q.search.setText(" Paying ");
            assertEquals(List.of("New group \"Paying\""), rows(q));
            Hand.key(q.search, "ESCAPE");
            assertEquals(1, closed);
            assertEquals(List.of(), picked);
            Hand.key(q.search, "ENTER");
            assertEquals(List.of(Into.fresh("Paying")), picked);
            q.search.setText("cart");
            assertEquals(List.of("Cart"), rows(q), "no second group with the same name");
        });
    }

    @Test
    void theGroupItIsInComesLastAndChangesNothing() throws Exception {
        Desk.ui(() -> {
            QuickGroup q = open(orders);
            assertEquals(List.of("Login", "Cart", "New group", "Orders"), rows(q));
            try (Hand h = new Hand(q, 460, 360)) {
                h.click(q.list, middle(q, 3), 0, () -> { });
                assertEquals(List.of(), picked);
                h.click(q.list, middle(q, 1), 0, () -> { });
                assertEquals(List.of(Into.group(cart)), picked);
            }
        });
    }

    private static Point middle(QuickGroup q, int row) {
        Rectangle r = q.list.getCellBounds(row, row);
        return new Point(60, r.y + r.height / 2);
    }
}
