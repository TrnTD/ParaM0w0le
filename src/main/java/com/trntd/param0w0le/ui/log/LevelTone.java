package com.trntd.param0w0le.ui.log;

import com.trntd.param0w0le.log.LogLevel;
import com.trntd.param0w0le.ui.kit.Tone;

/** Mau cua tung muc do. Nut loc va chu trong bang deu lay o day, nen luon giong nhau. */
final class LevelTone {

    private LevelTone() { }

    static Tone of(LogLevel l) {
        return switch (l) {
            case FOUND -> Tone.GREEN;
            case INFO -> Tone.BLUE;
            case WARNING -> Tone.AMBER;
            case ERROR -> Tone.RED;
            case DEBUG -> Tone.VIOLET;
        };
    }
}
