package com.goaltracker.util;

/** Escapes a single field for RFC 4180-style CSV output. */
public final class CsvUtil {
    private CsvUtil() { }

    public static String escape(String value) {
        if (value == null) return "";
        if (value.indexOf(',') < 0 && value.indexOf('"') < 0
                && value.indexOf('\n') < 0 && value.indexOf('\r') < 0) return value;
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
