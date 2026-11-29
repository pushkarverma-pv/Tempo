package com.goaltracker.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Creates and validates unpredictable per-session CSRF tokens. */
public final class CsrfUtil {
    private static final SecureRandom RNG = new SecureRandom();

    private CsrfUtil() { }

    public static String generateToken() {
        byte[] token = new byte[32];
        RNG.nextBytes(token);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(token);
    }

    public static boolean isValidToken(String expected, String supplied) {
        if (expected == null || supplied == null) return false;
        return MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
