package com.trntd.param0w0le.ui.apis;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Cach nguoi dung dang xem bang API. Giu qua lan dung lai giao dien khi Burp doi mau. */
public final class TableMemory {

    /** Khoa cua phan "Not in a group" trong folded. */
    static final String REST = "rest";

    /** Null: theo thu tu chay neu host co nhom, khong thi theo duong dan. */
    Col sort;
    boolean down;
    /** Be rong nguoi dung tu keo. */
    final Map<Col, Integer> widths = new EnumMap<>(Col.class);
    final ApiFilters filters = new ApiFilters();
    /** Nhom dang thu gon. */
    final Set<Object> folded = new HashSet<>();
    /** So cua cac API dang hien het ket qua, nguoi dung da bam "2 more". */
    final Set<Integer> allFinds = new HashSet<>();
    /** So cua cac API dang mo dong gom "3 false positives". */
    final Set<Integer> wrongOpen = new HashSet<>();
    /** Nguoi dung da tu keo vach ngan duoi bang, nen bang khong tu doi chieu cao nua. */
    boolean split;

    /** Dang xep theo thu tu chay cua nhom, chi khi do moi keo doi thu tu duoc. */
    boolean byOrder(boolean groups) { return groups && (sort == null || sort == Col.ORDER); }

    Col sort(boolean groups) { return sort != null && (groups || sort != Col.ORDER) ? sort : groups ? Col.ORDER : Col.PATH; }

    void sortBy(Col c, boolean groups) {
        down = c != Col.ORDER && sort(groups) == c && !down;
        sort = c;
    }

    /** Host khac co duong dan dai ngan khac, nen be rong tu keo khong con dung. */
    public void otherHost() { widths.clear(); }

    void fold(Object key) { if (!folded.remove(key)) folded.add(key); }
}
