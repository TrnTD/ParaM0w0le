package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.log.LoggedRequest;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.log.rows.UndoStack;

import javax.swing.RowSorter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Nhung gi nguoi dung da chinh trong tab Logger. Con nguyen khi giao dien duoc dung lai vi Burp doi mau. */
final class LoggerMemory {

    private static final Map<UiState, LoggerMemory> ALL = new WeakHashMap<>();

    final UndoStack<LoggedRequest> undo = new UndoStack<>();
    final Map<LoggerColumn, Integer> widths = new EnumMap<>(LoggerColumn.class);
    /** Chi co nhung cot nguoi dung da tu bat hoac tat. */
    final Map<LoggerColumn, Boolean> columns = new EnumMap<>(LoggerColumn.class);
    List<? extends RowSorter.SortKey> sort = List.of();
    String search = "";
    LoggerFilter filter = LoggerFilter.ALL;
    /** Gia tri cua o loc API, vi filter chi giu so API that chu khong biet nguoi dung chon "Selected API". */
    int api = ApiPicker.EVERY;
    boolean follow = true;
    LoggedRequest open;

    private LoggerMemory() { }

    static LoggerMemory of(UiState s) { return ALL.computeIfAbsent(s, k -> new LoggerMemory()); }
}
