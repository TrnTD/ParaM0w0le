package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.support.Desk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Hai scan chay song song co the lay so truoc ma ghi vao sau. */
class FindingStoreTest {

    @Test
    void undoKeepsTheOrderEvenWhenTwoScansFindSomethingAtOnce() throws Exception {
        try (Desk d = new Desk(false)) {
            ApiEntry api = d.apis.get(0);
            Finding one = Finding.draft(ScanKind.QUERY, "one", "query").finish(1, api);
            Finding two = Finding.draft(ScanKind.QUERY, "two", "query").finish(2, api);
            FindingStore store = new FindingStore();
            store.add(two);
            store.add(one);
            List<Finding> before = List.copyOf(store.all());
            assertEquals(List.of(one, two), before);
            store.remove(List.of(one));
            store.restore(List.of(one));
            assertEquals(before, List.copyOf(store.all()));
        }
    }
}
