package com.trntd.param0w0le.ui.setup;

import com.trntd.param0w0le.ui.kit.Spans.Span;
import com.trntd.param0w0le.ui.kit.TickBox;

/**
 * Mot scan hien ra sao trong danh sach tick.
 * number: thu tu chay, rong neu khong co. word: tinh trang hoac ly do khong hop. small: chu nho canh ten.
 * place, movable: vi tri trong nhung scan doi thu tu duoc; movable nho hon 2 thi khong co nut doi thu tu.
 */
public record Face(TickBox.State tick, String number, boolean can, Span word, String small, int place, int movable) { }
