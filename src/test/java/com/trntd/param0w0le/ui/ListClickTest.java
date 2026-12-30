package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Exchange;
import com.trntd.param0w0le.net.Resp;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import com.trntd.param0w0le.support.Lab;
import com.trntd.param0w0le.ui.logger.LoggerView;
import org.junit.jupiter.api.Test;

import javax.swing.JTable;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Bam chuot that vao Logger va khung log trong luc nhip cap nhat van chay. */
class ListClickTest {

    /** Bang dang hien co cot dau ten nay. */
    static JTable table(Container in, String first) {
        return Desk.find(in, JTable.class, t -> t.isShowing() && t.getColumnCount() > 0 && t.getColumnName(0).equals(first));
    }

    /** Scan van dang gui them trong luc bam, va co ca lan ve khong qua dong ho. */
    @Test
    void logger() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            Hand[] h = new Hand[1];
            JTable[] t = new JTable[1];
            LoggerView[] v = new LoggerView[1];
            Desk.ui(() -> {
                d.state.go(UiState.View.LOGGER);
                h[0] = new Hand(d.tab, 1440, 860);
                t[0] = table(d.tab, "#");
                v[0] = Desk.find(d.tab, LoggerView.class, x -> true);
                t[0].scrollRectToVisible(t[0].getCellRect(0, 0, true));
            });
            Runnable busy = () -> {
                more(d);
                Tick.of(d.tab);
                v[0].refresh();
            };
            for (int i : new int[]{4, 2, 7}) {
                Desk.ui(() -> {
                    String want = cell(t[0], i);
                    h[0].click(t[0], Hand.row(t[0], i, 6), 0, busy);
                    assertEquals(want, cell(t[0], t[0].getSelectedRow()));
                });
                opened(v[0], t[0], i);
            }
            Desk.ui(() -> {
                h[0].press(t[0], Hand.row(t[0], 1, 6));
                busy.run();
                h[0].drag(t[0], Hand.row(t[0], 3, 6));
                busy.run();
                h[0].release();
                assertEquals(List.of(1, 2, 3), Arrays.stream(t[0].getSelectedRows()).boxed().toList());
            });
            opened(v[0], t[0], 3);
            Desk.ui(h[0]::close);
        }
    }

    /** Logger cho mot chut roi moi doc tin nhan khi dong duoc doi lien tuc. */
    private static void opened(LoggerView v, JTable t, int row) throws Exception {
        Thread.sleep(300);
        Desk.ui(() -> assertEquals(cell(t, row), v.open() == null ? "nothing" : String.valueOf(v.open().id()), "the message below is the clicked one"));
    }

    private static String cell(JTable t, int row) { return ((com.trntd.param0w0le.ui.kit.FlatTable.Cell) t.getValueAt(row, 0)).text(); }

    private static void more(Desk d) {
        d.lab.engine.requests().add(d.apis.get(0), ScanKind.QUERY, new Exchange(Lab.get("/more"), Resp.parse("HTTP/1.1 200 OK\r\n\r\nx", 5)));
    }

    @Test
    void log() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY, ScanKind.HEADER)) {
            Desk.ui(() -> {
                d.state.go(UiState.View.FINDINGS);
                try (Hand h = new Hand(d.tab, 1440, 860)) {
                    Tick.of(d.tab);
                    // khung log dong san, nguoi dung bam vao dong mong de mo
                    java.awt.Component open = Desk.button(Desk.find(d.tab, com.trntd.param0w0le.ui.log.LogPanel.class, x -> true), "Log");
                    h.click(open, Hand.middle(open), 0, () -> Tick.of(d.tab));
                    h.settle();
                    Tick.of(d.tab);
                    h.settle();
                    JTable t = Desk.find(d.tab, JTable.class, x -> x.isShowing() && x.getTableHeader() == null);
                    for (int i : new int[]{1, 0, 1}) {
                        h.click(t, Hand.row(t, i, 0), 0, () -> {
                            d.lab.log.info("more");
                            Tick.of(d.tab);
                            d.state.refresh();
                        });
                        Tick.of(d.tab);
                        assertEquals(List.of(i), Arrays.stream(t.getSelectedRows()).boxed().toList());
                    }
                }
            });
        }
    }
}
