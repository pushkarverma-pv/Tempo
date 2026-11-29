package com.goaltracker.util;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void correctPasswordVerifies() {
        String stored = PasswordUtil.hash("Admin@123");
        assertTrue(PasswordUtil.verify("Admin@123", stored));
    }

    @Test
    void wrongPasswordFails() {
        String stored = PasswordUtil.hash("Admin@123");
        assertFalse(PasswordUtil.verify("admin@123", stored));
    }

    @Test
    void hashesUseBcryptAndDifferentSalts() {
        assertTrue(PasswordUtil.hash("same").startsWith("$2a$"));
        assertNotEquals(PasswordUtil.hash("same"), PasswordUtil.hash("same"));
    }

    @Test
    void storedValueIsNotThePlainPassword() {
        assertFalse(PasswordUtil.hash("hunter22").contains("hunter22"));
    }

    @Test
    void nullOrMalformedStoredValueNeverVerifies() {
        assertFalse(PasswordUtil.verify("x", null));
        assertFalse(PasswordUtil.verify("x", "no-colon-here"));
        assertFalse(PasswordUtil.verify(null, PasswordUtil.hash("x")));
    }

    @Test
    void oldSaltedSha256HashesVerifyAndNeedRehashing() throws Exception {
        String oldHash = legacyHash("Admin@123");
        assertTrue(PasswordUtil.verify("Admin@123", oldHash));
        assertFalse(PasswordUtil.verify("wrong", oldHash));
        assertTrue(PasswordUtil.needsRehash(oldHash));
        assertFalse(PasswordUtil.needsRehash(PasswordUtil.hash("Admin@123")));
    }

    private String legacyHash(String password) throws Exception {
        byte[] salt = HexFormat.of().parseHex("00112233445566778899aabbccddeeff");
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(salt);
        String hash = HexFormat.of().formatHex(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        return HexFormat.of().formatHex(salt) + ":" + hash;
    }
}
