package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.net.Service;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.support.Shots;

import java.io.File;
import java.util.List;

/** Chup tab Findings khi mot input co tren nhieu API va nhieu host. Chay: gradlew snapshots -Pshots=findings.FindShots. */
public final class FindShots {

    private FindShots() { }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0], "findings");
        out.mkdirs();
        for (boolean dark : new boolean[]{false, true}) {
            Shots.look(dark);
            try (Finds f = new Finds()) {
                Finding a = f.first("alpha");
                f.lab.settings.set(null, "use key", false);
                var more = f.lab.engine.add(List.of(new Exchange(Lab.get("/a0?y=2"), Resp.none()),
                        new Exchange(Lab.get("/a0?x=2").withService(new Service("other.shop.test", 443, true)), Resp.none())), List.<ScanKind>of()).added();
                int[] id = {9_000};
                f.lab.engine.findings().restore(more.stream().map(x -> Finding.draft(a.kind(), a.name(), a.input()).title(a.title()).summary(a.summary()).severity(a.severity()).finish(id[0]++, x)).toList());
                Desk.ui(() -> {
                    f.open(dark);
                    try (Hand h = new Hand(f.tab, 1600, 1000)) {
                        f.pick("alpha");
                        a.falsePositive(true);
                        f.all().get(f.all().size() - 1).tag().mark(Mark.ORANGE);
                        f.state.select(a);
                        f.state.refresh();
                        h.settle();
                        Shots.save(f.tab, 1600, 1000, new File(out, (dark ? "dark" : "light") + "-one-api.png"));
                    }
                });
            }
        }
        System.exit(0);
    }
}
