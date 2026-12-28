package com.medai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UtilTest {
    @Test
    void redactsIdentifiersButKeepsClinicalNumbers() {
        String out = Redactor.clean("MRN: 448812, call 98765 43210, a@b.com. EBL 350 ml, 2026-12-07, BP 120/80");
        assertFalse(out.contains("448812"));
        assertFalse(out.contains("43210"));
        assertFalse(out.contains("a@b.com"));
        assertTrue(out.contains("350 ml"));
        assertTrue(out.contains("2026-12-07"));
        assertTrue(out.contains("120/80"));
    }

    @Test
    void chunksWithinSize() {
        var chunks = ResourceController.chunk("word ".repeat(1000), 100);
        assertTrue(chunks.stream().allMatch(c -> c.length() <= 100));
        assertEquals(1000, String.join(" ", chunks).split(" ").length);
    }

    @Test
    void csvEscapes() {
        assertEquals("\"'=1+1\"", CaseController.csv("=1+1"));
        assertEquals("\"a \"\"b\"\"\"", CaseController.csv("a \"b\""));
    }
}
