package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogEntry;
import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.ApiPicker;
import com.trntd.param0w0le.ui.UiState;
import com.trntd.param0w0le.ui.log.rows.UndoStack;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Nhung gi nguoi dung da chinh o khung log. Con nguyen khi giao dien duoc dung lai vi Burp doi mau. */
final class LogMemory {

    private static final Map<UiState, LogMemory> ALL = new WeakHashMap<>();

    final Set<LogLevel> levels = EnumSet.complementOf(EnumSet.of(LogLevel.DEBUG));
    final UndoStack<LogEntry> undo = new UndoStack<>();
    /** Gia tri cua ApiPicker. */
    int api = ApiPicker.EVERY;
    String search = "";
    /** Mac dinh chi hien mot dong, de danh cho cho request va response. */
    boolean collapsed = true;
    boolean maximised;

    private LogMemory() { }

    static LogMemory of(UiState s) { return ALL.computeIfAbsent(s, k -> new LogMemory()); }
}
