package com.trntd.param0w0le.ui.apis;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.ui.Tick;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Tone;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static com.trntd.param0w0le.support.Desk.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Nguoi dung che ket qua dang mo bi chim vao nen hong, roi lai che no mat mau H, M, L. */
class FoundBackTest {

    @Test
    void clickingAFindMarksItAndKeepsTheColourOfItsBug() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            ui(() -> {
                try (Hand h = new Hand(d.tab, 1860, 1300)) {
                    Tick.of(d.tab);
                    h.settle();
                    ApiGrid grid = Desk.find(d.tab, ApiGrid.class, g -> true);
                    ApiEntry a = d.apis.stream().filter(x -> !grid.view.found.list(x).isEmpty()).findFirst().orElseThrow();
                    Finding f = grid.view.found.list(a).get(0);
                    Rectangle r = find(grid, a);
                    h.click(grid, new Point(r.x + 60, r.y + 10), 0, () -> Tick.of(d.tab));
                    Tick.of(d.tab);
                    h.settle();
                    assertSame(f, d.state.finding());

                    r = find(grid, a);
                    BufferedImage shot = new BufferedImage(grid.getWidth(), grid.getHeight(), BufferedImage.TYPE_INT_RGB);
                    grid.paint(shot.getGraphics());
                    // giua than con bo, ben trai chu cai
                    assertEquals(Bug.color(f.severity()), new Color(shot.getRGB(r.x + 6 + 6, r.y + r.height / 2 + 2)));
                    assertEquals(Tone.ROSE.tint(true), new Color(shot.getRGB(r.x + r.width - 8, r.y + 3)));
                    assertEquals(Palette.now().accent(), new Color(shot.getRGB(r.x + 1, r.y + r.height / 2)));
                    assertEquals(Palette.now().bg(), new Color(shot.getRGB(r.x + r.width / 2, r.y - 1)));
                }
            });
        }
    }

    private static Rectangle find(ApiGrid grid, ApiEntry a) {
        int row = grid.indexOf(a);
        Rectangle r = FoundCell.at(grid.view.cols, 0, grid.view.plain());
        Rectangle c = grid.getCellBounds(row, row);
        r.translate(c.x, c.y);
        return r;
    }
}
