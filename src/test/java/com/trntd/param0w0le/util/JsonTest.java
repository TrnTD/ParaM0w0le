package com.trntd.param0w0le.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class JsonTest {

    @Test
    void roundTrips() {
        String s = "{\"a\":[1,true,null,\"x\\\"y\"],\"b\":{\"c\":-1.5e3}}";
        assertEquals(s, Json.write(Json.parse(s)));
    }

    @Test
    void remembersWhereValuesAre() {
        String s = "{ \"a\" : \"hello\", \"n\": 42 }";
        Json.Obj o = assertInstanceOf(Json.Obj.class, Json.parse(s));
        Json.Str a = assertInstanceOf(Json.Str.class, o.map().get("a"));
        Json.Lit n = assertInstanceOf(Json.Lit.class, o.map().get("n"));
        assertEquals("hello", s.substring(a.start(), a.end()));
        assertEquals("42", s.substring(n.start(), n.end()));
    }

    @Test
    void rejectsWhatIsNotJson() {
        for (String s : new String[]{"", "hello", "{\"a\":}", "[1,2", "{\"a\":1} x", "a=1&b=2", "\"text\""}) assertNull(Json.parse(s), s);
    }
}
