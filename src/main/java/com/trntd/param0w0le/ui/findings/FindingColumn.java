package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.ui.kit.Bug;
import com.trntd.param0w0le.ui.kit.FlatTable.Cell;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.util.Text;

import java.awt.Color;
import java.awt.Font;
import java.util.Comparator;

/** Cac cot cua bang: chu hien ra, va cach sap xep. */
enum FindingColumn {
    NAME("Name", 185, Comparator.comparing(g -> g.first().name(), String.CASE_INSENSITIVE_ORDER)),
    INPUT("Input", 95, Comparator.comparing(g -> g.first().input(), String.CASE_INSENSITIVE_ORDER)),
    FOUND_ON("Found on", 150, Comparator.<InputGroup, Integer>comparing(InputGroup::size).thenComparing(g -> g.first().api())),
    RESULT("Result", 200, Comparator.comparing(g -> g.first().title())),
    SEVERITY("Severity", 120, Comparator.comparing(g -> g.first().severity())),
    NOTE("Note", 95, Comparator.<InputGroup, Boolean>comparing(g -> g.note().isEmpty()).thenComparing(InputGroup::note, String.CASE_INSENSITIVE_ORDER));

    final String title;
    final int width;
    final Comparator<InputGroup> order;

    FindingColumn(String title, int width, Comparator<InputGroup> order) {
        this.title = title;
        this.width = width;
        this.order = order;
    }

    Cell cell(InputGroup g) {
        Finding f = g.first();
        Palette p = Palette.now();
        boolean wrong = g.allWrong();
        Color color = wrong ? p.soft() : null;
        return switch (this) {
            case NAME -> new Cell(f.name(), color, Look.code().deriveFont(Font.BOLD));
            case INPUT -> new Cell(Text.capital(f.input()), color, null);
            case FOUND_ON -> new Cell(g.size() > 1 ? g.size() + " APIs" + (g.hosts() > 1 ? ", " + g.hosts() + " hosts" : "") : f.api(), color, g.size() > 1 ? Look.bold(0) : null);
            case RESULT -> new Cell((wrong ? "False positive: " : "") + f.title() + (!wrong && g.wrong() > 0 ? " (" + g.wrong() + " false positive)" : ""), color, null);
            case SEVERITY -> new Cell(f.severity().label, wrong ? p.soft() : null, Look.bold(0), new Bug(f.severity(), wrong));
            case NOTE -> new Cell(g.note().replace('\n', ' '), color, null);
        };
    }
}
