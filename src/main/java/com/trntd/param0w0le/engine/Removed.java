package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.Finding;
import com.trntd.param0w0le.model.ScanKind;

import java.util.List;
import java.util.Map;

/** Nhung gi vua bi xoa khoi danh sach API, de hoan tac duoc. cut: cac scan dang do luc xoa, chi nhung scan nay phai chay lai. */
public record Removed(List<ApiEntry> apis, List<Finding> findings, Map<ApiEntry, List<ScanKind>> cut) {
}
