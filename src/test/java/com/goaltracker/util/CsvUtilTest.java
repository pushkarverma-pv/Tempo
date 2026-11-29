package com.goaltracker.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CsvUtilTest {

    @Test
    void escapesCommasQuotesAndLineBreaks() {
        assertEquals("\"Goal, phase 1\"", CsvUtil.escape("Goal, phase 1"));
        assertEquals("\"Goal \"\"quoted\"\"\"", CsvUtil.escape("Goal \"quoted\""));
        assertEquals("\"Two\nlines\"", CsvUtil.escape("Two\nlines"));
        assertEquals("", CsvUtil.escape(null));
        assertEquals("Plain goal", CsvUtil.escape("Plain goal"));
    }
}
