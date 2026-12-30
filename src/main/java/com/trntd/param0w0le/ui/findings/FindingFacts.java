package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.CheckNote;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.ui.kit.InputWord;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.MarkIcon;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.SeverityLabel;
import com.trntd.param0w0le.ui.kit.SideRow;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.WrapText;

import javax.swing.JLabel;
import java.awt.Component;
import java.awt.Font;

/** Cac dong chu ke mot ket qua. Dung chung cho cot trai cua tab APIs va tab Findings. */
final class FindingFacts {

    private FindingFacts() { }

    /** Ten, muc do, chuyen gi xay ra, va scan nao tim ra. */
    static void head(Stack to, Finding f) {
        Palette p = Palette.now();
        WrapText name = new WrapText(f.name(), Look.code().deriveFont(f.falsePositive() ? Font.PLAIN : Font.BOLD, Look.font().getSize2D()), f.falsePositive() ? p.soft() : p.ink());
        Component level = f.falsePositive() ? Look.soft("False positive") : SeverityLabel.of(f.severity());
        to.put(new SideRow(name, level), 0);
        to.put(new WrapText(f.title(), Look.font(), f.falsePositive() ? p.soft() : p.ink()), 1);
        JLabel by = Look.soft(InputWord.full(f) + ", found by " + f.kind().label);
        if (f.tag().mark() != Mark.NONE) by.setIcon(new MarkIcon(f.tag().mark()));
        to.put(by, 1);
    }

    /** Giai thich, ghi chu, va tung buoc da kiem tra. */
    static void details(Stack to, Finding f) {
        Palette p = Palette.now();
        to.put(new WrapText(f.summary(), Look.font(), p.ink()), 6);
        if (f.falsePositive()) to.put(new WrapText("Marked as false positive. It isn't counted.", Look.font(), p.warn()), 6);
        if (!f.tag().note().isEmpty()) to.put(new WrapText("Note: " + f.tag().note(), Look.font(), p.ink()), 6);
        String again = Rechecks.status(f);
        if (!again.isEmpty()) to.put(new WrapText(again), 6);
        for (CheckNote c : f.checks()) to.put(new CheckLine(c), 2);
    }

    /** Doi khi bat ky chu nao o tren doi. */
    static String key(Finding f) { return f.id() + "|" + f.falsePositive() + f.tag().mark() + "|" + f.tag().note() + "|" + Rechecks.status(f); }
}
