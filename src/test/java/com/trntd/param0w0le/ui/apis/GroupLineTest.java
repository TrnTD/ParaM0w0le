package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ApiGroup;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.Palette;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Nguoi dung che nen xam cua nhom va API lan vao nhau: nhom khong to nen nua, duong noi cho biet API thuoc nhom nao. */
class GroupLineTest {

    private static final int LINE = ApiCols.TICK_AT + 26 + GroupLine.AT;

    private ApiGrid grid;
    private BufferedImage shot;

    @AfterEach
    void light() { Palette.dark(false); }

    private Color at(int x, int y) { return new Color(shot.getRGB(x, y)); }

    private Rectangle row(ApiEntry a) { return grid.getCellBounds(grid.indexOf(a), grid.indexOf(a)); }

    private void shoot() {
        shot = new BufferedImage(grid.getWidth(), grid.getHeight(), BufferedImage.TYPE_INT_RGB);
        grid.paint(shot.getGraphics());
    }

    @Test
    void aLineRunsFromTheGroupToItsLastApiAndNoFurther() throws Exception {
        for (boolean dark : new boolean[]{false, true}) {
            Palette.dark(dark);
            try (Desk d = new Desk(false)) {
                ui(() -> {
                    try (Hand h = new Hand(d.tab, 1860, 1300)) {
                        ApiGroup g = d.state.engine.groups().create(d.state.host(), "Orders", d.apis.subList(0, 3));
                        d.state.refresh();
                        h.settle();
                        Tick.of(d.tab);
                        h.settle();
                        grid = Desk.find(d.tab, ApiGrid.class, x -> true);
                        shoot();
                        Palette p = Palette.now();
                        Rectangle head = grid.getCellBounds(grid.indexOf(g), grid.indexOf(g));
                        assertEquals(p.bg(), at(400, head.y + 6), "the group has no fill");
                        assertEquals(p.off(), at(LINE, head.y + head.height - 2));
                        for (int i = 0; i < 3; i++) {
                            Rectangle r = row(d.apis.get(i));
                            assertEquals(p.off(), at(LINE, r.y + 2), "API " + i);
                            assertEquals(i < 2 ? p.off() : p.bg(), at(LINE, r.y + r.height - 3), "below API " + i);
                        }
                        for (ApiEntry a : d.apis.subList(3, 6)) assertEquals(p.bg(), at(LINE, row(a).y + 4), "not in a group");

                        h.click(grid, new Point(90, head.y + head.height / 2), 0, () -> Tick.of(d.tab));
                        Tick.of(d.tab);
                        h.settle();
                        assertEquals(-1, grid.indexOf(d.apis.get(0)));
                        shoot();
                        assertEquals(p.bg(), at(LINE, head.y + head.height - 2), "folded");
                    }
                });
            }
        }
    }

    @Test
    void theOpenApiIsTheOnlyRowWithAFillAndItStartsAfterTheLine() throws Exception {
        try (Desk d = new Desk(false)) {
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 1300)) {
                    ApiEntry a = d.apis.get(1);
                    d.state.engine.groups().create(d.state.host(), "Orders", d.apis.subList(0, 3));
                    d.state.refresh();
                    h.settle();
                    grid = Desk.find(d.tab, ApiGrid.class, x -> true);
                    h.click(grid, new Point(400, row(a).y + 14), 0, () -> Tick.of(d.tab));
                    Tick.of(d.tab);
                    h.settle();
                    shoot();
                    Palette p = Palette.now();
                    int low = row(a).y + row(a).height - 4;
                    assertEquals(p.bg(), at(3, low));
                    assertEquals(p.off(), at(LINE, low));
                    assertEquals(p.bg(), at(ApiCell.INDENT - 1, low));
                    assertEquals(p.accent(), at(ApiCell.INDENT + 1, low));
                    assertEquals(p.wash(), at(ApiCell.INDENT + 6, low));
                    assertNotEquals(p.wash(), at(ApiCell.INDENT + 6, row(d.apis.get(0)).y + 4));
                    // goc bo nhe, ben phai chua mep, va ke manh khong cat ngang goc
                    int top = row(a).y;
                    int right = grid.getWidth() - 7;
                    assertNotEquals(p.accent(), at(ApiCell.INDENT, top));
                    assertNotEquals(p.wash(), at(right, top));
                    assertEquals(p.wash(), at(right, top + 8));
                    assertEquals(p.bg(), at(right + 3, top + 8));
                    assertEquals(p.bg(), at(400, top - 1));
                    assertEquals(p.bg(), at(400, top + row(a).height - 1));
                }
            });
        }
    }
}
