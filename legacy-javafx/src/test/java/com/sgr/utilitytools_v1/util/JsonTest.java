package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> obj(Object o) {
        return (Map<String, Object>) o;
    }

    @Test
    void bracesInsideStringsAreJustText() {
        Object parsed = Json.parse("[{\"id\":\"1\",\"content\":\"export PATH=${HOME}/bin {x}\"}]");
        Map<String, Object> first = obj(((List<?>) parsed).get(0));
        assertEquals("export PATH=${HOME}/bin {x}", first.get("content"));
    }

    @Test
    void backslashesSurviveARoundTrip() {
        String original = "C:\\temp\\new\\table\t\"quoted\"\nline2 \\n literal";
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("path", original);
        String json = Json.stringifyPretty(List.of(m));

        Map<String, Object> back = obj(((List<?>) Json.parse(json)).get(0));
        assertEquals(original, back.get("path"));
    }

    @Test
    void parsesAllValueTypes() {
        Map<String, Object> m = obj(Json.parse(
                "{\"s\":\"a\",\"i\":42,\"neg\":-7,\"d\":1.5,\"e\":1e2,\"t\":true,\"f\":false,\"n\":null,\"l\":[1,[2]],\"o\":{}}"));
        assertEquals("a", m.get("s"));
        assertEquals(42L, m.get("i"));
        assertEquals(-7L, m.get("neg"));
        assertEquals(1.5, m.get("d"));
        assertEquals(100.0, m.get("e"));
        assertEquals(true, m.get("t"));
        assertEquals(false, m.get("f"));
        assertNull(m.get("n"));
        assertTrue(m.containsKey("n"));
        assertEquals(List.of(1L, List.of(2L)), m.get("l"));
        assertTrue(obj(m.get("o")).isEmpty());
    }

    @Test
    void understandsUnicodeEscapes() {
        assertEquals("café ☕", Json.parse("\"caf\\u00e9 \\u2615\""));
        assertEquals("a/b", Json.parse("\"a\\/b\""));
    }

    @Test
    void controlCharactersAreEscapedOnWrite() {
        String json = Json.stringifyPretty("a\u0001b");
        assertEquals("\"a\\u0001b\"\n", json);
        assertEquals("a\u0001b", Json.parse(json));
    }

    @Test
    void rejectsMalformedJson() {
        for (String bad : new String[]{"", "[1,", "{\"a\" 1}", "[1,]x", "{\"a\":1}}", "\"abc", "[01x]", "{'a':1}", "\"\\q\""}) {
            assertThrows(Json.JsonException.class, () -> Json.parse(bad), "deveria rejeitar: " + bad);
        }
    }

    @Test
    void rejectsExcessiveNesting() {
        String deep = "[".repeat(200) + "]".repeat(200);
        assertThrows(Json.JsonException.class, () -> Json.parse(deep));
    }

    @Test
    void emptyContainersAndFieldHelpers() {
        assertEquals("[]\n", Json.stringifyPretty(List.of()));
        Map<String, Object> m = obj(Json.parse("{\"a\":\"x\",\"n\":5,\"b\":true,\"sn\":\" 7 \",\"bad\":\"zz\"}"));
        assertEquals("x", Json.string(m, "a", "?"));
        assertEquals("?", Json.string(m, "missing", "?"));
        assertEquals(5, Json.integer(m, "n", 0));
        assertEquals(7, Json.integer(m, "sn", 0));
        assertEquals(9, Json.integer(m, "bad", 9));
        assertTrue(Json.bool(m, "b", false));
    }
}
