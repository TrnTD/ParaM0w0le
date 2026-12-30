package com.trntd.param0w0le.engine;

import com.trntd.param0w0le.model.ApiEntry;

import java.util.List;

/** Ket qua them API: them duoc nhung gi, bao nhieu bi bo vi giong nhau hay vi bo loc. */
public record AddResult(List<ApiEntry> added, int same, int filtered) {
}
