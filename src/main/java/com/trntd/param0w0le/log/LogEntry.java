package com.trntd.param0w0le.log;

import com.trntd.param0w0le.model.ScanRun;

import java.time.LocalTime;

/**
 * Mot dong log. findingId = 0 khi dong nay khong gan voi ket qua nao, apiId = 0 khi noi ve moi API.
 * run: lan scan da ghi dong nay, null khi la su kien chung.
 */
public record LogEntry(int id, LocalTime time, LogLevel level, int apiId, String api, String text, int findingId, ScanRun run) implements Numbered {
}
