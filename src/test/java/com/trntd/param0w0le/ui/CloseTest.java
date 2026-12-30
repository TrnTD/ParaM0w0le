package com.trntd.param0w0le.ui;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import com.trntd.param0w0le.support.Hand;
import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;

import static org.junit.jupiter.api.Assertions.assertNull;

/** Go extension trong Burp thi khong duoc de lai gi trong bo nho. */
class CloseTest {

    private static WeakReference<UiState> use() throws Exception {
        try (Desk d = new Desk(true, ScanKind.QUERY)) {
            Desk.ui(() -> {
                try (Hand h = new Hand(d.tab, 1440, 860)) {
                    for (UiState.View v : UiState.View.values()) {
                        d.state.go(v);
                        Tick.of(d.tab);
                        h.settle();
                    }
                }
            });
            return new WeakReference<>(d.state);
        }
    }

    @Test
    void nothingIsLeftBehind() throws Exception {
        WeakReference<UiState> gone = use();
        // man hinh vua dong con nam lai trong Swing cho toi khi co man hinh khac thay
        use();
        for (int i = 0; i < 20 && gone.get() != null; i++) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull(gone.get());
    }
}
