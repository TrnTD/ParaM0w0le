package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.InsertionPoints;
import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.util.Text;

import java.util.List;

/** Chay mot phep kiem tra lan luot tren moi param co san cua API. */
public record ParamScan(ParamCheck check) implements Scan {

    @Override
    public void run(ScanContext c) {
        List<InsertionPoint> points = InsertionPoints.of(c.base(), c.options());
        c.job().total(points.size());
        c.info("Started " + check.kind().label + ": " + Text.plural(points.size(), "param"));
        for (InsertionPoint p : points) {
            check.check(c, c.base(), p);
            c.job().addTested(1);
        }
    }
}
