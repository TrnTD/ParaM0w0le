package com.trntd.param0w0le.ui.logger;

import com.trntd.param0w0le.model.Mark;
import com.trntd.param0w0le.model.Tag;

import java.util.function.Predicate;

/** Loc theo mau va ghi chu nguoi dung da dat. */
record TagFilter(String label, Predicate<Tag> test) {

    static final TagFilter ANY = new TagFilter("Any highlight", t -> true);
    static final TagFilter MARKED = new TagFilter("Highlighted", t -> t.mark() != Mark.NONE);
    static final TagFilter NOTED = new TagFilter("Has a note", t -> !t.note().isEmpty());

    static TagFilter of(Mark m) { return new TagFilter(m.label, t -> t.mark() == m); }
}
