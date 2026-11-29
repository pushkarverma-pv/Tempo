package com.goaltracker.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.mindrot.jbcrypt.BCrypt;

/** BCrypt password hashing with support for verifying legacy salted SHA-256 hashes. */
public final class PasswordUtil {
    private static final SecureRandom RNG = new SecureRandom();
    private PasswordUtil() { }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(12, RNG));
    }

    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        if (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$")) {
            try {
                return BCrypt.checkpw(password, stored);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        if (!isLegacyHash(stored)) return false;
        String[] parts = stored.split(":", 2);
        try {
            byte[] salt = HexFormat.of().parseHex(parts[0]);
            return MessageDigest.isEqual(digest(salt, password).getBytes(StandardCharsets.UTF_8),
                    parts[1].getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean needsRehash(String stored) {
        return isLegacyHash(stored);
    }

    private static boolean isLegacyHash(String stored) {
        if (stored == null) return false;
        String[] parts = stored.split(":", 2);
        return parts.length == 2 && parts[1].matches("[0-9a-fA-F]{64}");
    }

    private static String digest(byte[] salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            return HexFormat.of().formatHex(md.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
