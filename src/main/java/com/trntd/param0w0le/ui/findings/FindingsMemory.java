package com.trntd.param0w0le.ui.findings;

import com.trntd.param0w0le.ui.UiState;

import javax.swing.RowSorter;
import javax.swing.SortOrder;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Bo loc va cach sap xep cua tab Findings. Con nguyen khi giao dien duoc dung lai vi Burp doi mau. */
final class FindingsMemory {

    private static final Map<UiState, FindingsMemory> ALL = new WeakHashMap<>();

    FindingFilter filter = FindingFilter.ALL;
    /** Chu dung nhu nguoi dung go, vi bo loc chi giu chu thuong. */
    String search = "";
    /** Sap theo muc do truoc, trong cung muc do thi giu thu tu cua kho ket qua. */
    List<? extends RowSorter.SortKey> sort = List.of(new RowSorter.SortKey(FindingColumn.SEVERITY.ordinal(), SortOrder.ASCENDING));
    /** Ket qua mo o lan ve truoc, de biet no vua bi xoa hay vua duoc doi tu noi khac. */
    int openId;

    private FindingsMemory() { }

    static FindingsMemory of(UiState s) { return ALL.computeIfAbsent(s, k -> new FindingsMemory()); }
}
