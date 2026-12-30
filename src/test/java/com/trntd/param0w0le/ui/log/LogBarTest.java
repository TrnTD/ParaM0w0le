package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.kit.FlatButton;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogBarTest {

    private static FlatButton box(int width) {
        FlatButton b = new FlatButton("x", null);
        b.setPreferredSize(new Dimension(width, 24));
        return b;
    }

    private static int height(LogBar bar, int width) {
        bar.setSize(width, 10);
        int h = bar.getPreferredSize().height;
        bar.setSize(width, h);
        bar.doLayout();
        List<Rectangle> all = Stream.of(bar.getComponents()).filter(Component::isVisible).map(Component::getBounds).toList();
        for (Rectangle r : all) {
            assertTrue(r.x >= 14 && r.x + r.width <= width - 14 && r.y >= 5 && r.y + r.height <= h - 5, width + ": " + r);
            for (Rectangle o : all) assertFalse(o != r && o.intersects(r), width + ": " + o + " over " + r);
        }
        return h;
    }

    @Test
    void theBarShrinksFirstAndWrapsOnlyWhenItMust() {
        LogBar bar = new LogBar();
        FlatButton flexible = box(200);
        bar.left(box(100));
        bar.left(flexible);
        bar.left(box(100));
        bar.right(box(150));
        bar.shrinks(flexible, 80);
        assertEquals(34, height(bar, 700));
        assertEquals(200, flexible.getWidth());
        assertEquals(34, height(bar, 520));
        assertTrue(flexible.getWidth() < 200 && flexible.getWidth() >= 80);
        assertEquals(64, height(bar, 440));
        assertEquals(124, height(bar, 240));
    }

    @Test
    void turningALevelOnDoesNotPushItsNeighbours() {
        LevelButton b = new LevelButton(LogLevel.ERROR, () -> { });
        b.count(7);
        int off = b.getPreferredSize().width;
        b.on(true);
        assertEquals(off, b.getPreferredSize().width);
        assertEquals("Error 7", b.getText());
        b.count(12_345);
        assertEquals("Error 12k", b.getText());
        b.count(0);
        assertEquals("Error 0", b.getText());
    }
}
